package dev.codex.pixelaod;

import android.os.BatteryManager;

import java.util.Locale;

/**
 * Maps Android/OPlus battery broadcasts to the Android 17 AOD battery status label, including
 * AOSP charging speed tiers (slowly / regular / rapidly / wirelessly) and bullet separator.
 */
final class PixelBatteryStatusPolicy {
    static final String SEPARATOR = " \u2022 ";
    static final long SLOW_CHARGING_THRESHOLD_MICROWATTS = 5_000_000L;
    static final long FAST_CHARGING_THRESHOLD_MICROWATTS = 20_000_000L;
    static final String EXTRA_CHARGING_STATUS = "android.os.extra.CHARGING_STATUS";
    static final int CHARGING_POLICY_DEFAULT = 1;
    static final int CHARGING_POLICY_ADAPTIVE_LONGLIFE = 4;
    static final long MAX_REMAINING_TIME_MILLIS = 24L * 60L * 60L * 1000L;
    private static final int DEFAULT_CHARGING_VOLTAGE_MICROVOLTS = 5_000_000;

    enum State {
        NONE,
        CHARGING_SLOWLY,
        CHARGING,
        CHARGING_RAPIDLY,
        CHARGING_WIRELESSLY,
        CHARGING_LIMITED,
        CHARGED
    }

    private PixelBatteryStatusPolicy() {
    }

    static State resolve(int levelPercent, int plugged, int status) {
        return resolve(levelPercent, plugged, status, -1, -1, false);
    }

    static State resolve(int levelPercent, int plugged, int status,
            int maxChargingCurrentMicroAmps, int maxChargingVoltageMicroVolts,
            boolean vendorFastCharge) {
        return resolve(levelPercent, plugged, status, maxChargingCurrentMicroAmps,
                maxChargingVoltageMicroVolts, vendorFastCharge, CHARGING_POLICY_DEFAULT);
    }

    static State resolve(int levelPercent, int plugged, int status,
            int maxChargingCurrentMicroAmps, int maxChargingVoltageMicroVolts,
            boolean vendorFastCharge, int chargingPolicy) {
        boolean connected = plugged != 0;
        if (!connected) {
            return State.NONE;
        }
        if (status == BatteryManager.BATTERY_STATUS_FULL
                || (levelPercent >= 100 && status == BatteryManager.BATTERY_STATUS_NOT_CHARGING)) {
            return State.CHARGED;
        }
        if (chargingPolicy == CHARGING_POLICY_ADAPTIVE_LONGLIFE
                || (status == BatteryManager.BATTERY_STATUS_NOT_CHARGING
                && levelPercent > 0 && levelPercent < 100)) {
            return State.CHARGING_LIMITED;
        }
        if (status != BatteryManager.BATTERY_STATUS_CHARGING) {
            return State.NONE;
        }
        if (vendorFastCharge) {
            return State.CHARGING_RAPIDLY;
        }
        long microwatts = computeChargingMicrowatts(
                maxChargingCurrentMicroAmps, maxChargingVoltageMicroVolts);
        if (microwatts >= FAST_CHARGING_THRESHOLD_MICROWATTS) {
            return State.CHARGING_RAPIDLY;
        }
        if (microwatts > 0L && microwatts < SLOW_CHARGING_THRESHOLD_MICROWATTS) {
            return State.CHARGING_SLOWLY;
        }
        if (plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS) {
            return State.CHARGING_WIRELESSLY;
        }
        return State.CHARGING;
    }

    static boolean isActivelyCharging(State state) {
        return state == State.CHARGING_SLOWLY
                || state == State.CHARGING
                || state == State.CHARGING_RAPIDLY
                || state == State.CHARGING_WIRELESSLY;
    }

    static long remainingTimeBucketMinutes(long remainingMillis) {
        if (remainingMillis <= 0L || remainingMillis > MAX_REMAINING_TIME_MILLIS) {
            return -1L;
        }
        return Math.max(1L, (remainingMillis + 30_000L) / 60_000L);
    }

    static String formatChargingTimeRemaining(long remainingMillis, Locale locale) {
        long totalMinutes = remainingTimeBucketMinutes(remainingMillis);
        if (totalMinutes <= 0L) {
            return "";
        }
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (isChineseLocale(locale)) {
            boolean traditional = isTraditionalChinese(locale);
            if (hours > 0L && minutes > 0L) {
                return traditional
                        ? "\u7d04 " + hours + " \u5c0f\u6642 " + minutes + " \u5206\u9418\u5f8c\u5145\u6eff"
                        : "\u7ea6 " + hours + " \u5c0f\u65f6 " + minutes + " \u5206\u949f\u540e\u5145\u6ee1";
            }
            if (hours > 0L) {
                return traditional
                        ? "\u7d04 " + hours + " \u5c0f\u6642\u5f8c\u5145\u6eff"
                        : "\u7ea6 " + hours + " \u5c0f\u65f6\u540e\u5145\u6ee1";
            }
            return traditional
                    ? "\u7d04 " + minutes + " \u5206\u9418\u5f8c\u5145\u6eff"
                    : "\u7ea6 " + minutes + " \u5206\u949f\u540e\u5145\u6ee1";
        }
        if (hours > 0L && minutes > 0L) {
            return hours + " hr " + minutes + " min until full";
        }
        if (hours > 0L) {
            return hours + " hr until full";
        }
        return minutes + " min until full";
    }

    static long computeChargingMicrowatts(int maxChargingCurrentMicroAmps,
            int maxChargingVoltageMicroVolts) {
        if (maxChargingCurrentMicroAmps <= 0) {
            return 0L;
        }
        int effectiveVoltage = maxChargingVoltageMicroVolts > 0
                ? maxChargingVoltageMicroVolts : DEFAULT_CHARGING_VOLTAGE_MICROVOLTS;
        return ((long) maxChargingCurrentMicroAmps * (long) effectiveVoltage) / 1_000_000L;
    }

    static String suffix(State state) {
        return suffix(state, Locale.ENGLISH);
    }

    static String suffix(State state, Locale locale) {
        return suffix(state, locale, -1L);
    }

    static String suffix(State state, Locale locale, long chargingTimeRemainingMillis) {
        if (state == null || state == State.NONE) {
            return "";
        }
        String base = baseSuffix(state, locale);
        if (base.isEmpty() || !isActivelyCharging(state)) {
            return base;
        }
        String eta = formatChargingTimeRemaining(chargingTimeRemainingMillis, locale);
        return eta.isEmpty() ? base : base + SEPARATOR + eta;
    }

    private static String baseSuffix(State state, Locale locale) {
        if (isChineseLocale(locale)) {
            boolean traditional = isTraditionalChinese(locale);
            switch (state) {
                case CHARGING_SLOWLY:
                    return traditional
                            ? SEPARATOR + "\u6162\u901f\u5145\u96fb\u4e2d"
                            : SEPARATOR + "\u6b63\u5728\u6162\u901f\u5145\u7535";
                case CHARGING_RAPIDLY:
                    return traditional
                            ? SEPARATOR + "\u5feb\u901f\u5145\u96fb\u4e2d"
                            : SEPARATOR + "\u6b63\u5728\u5feb\u901f\u5145\u7535";
                case CHARGING_WIRELESSLY:
                    return traditional
                            ? SEPARATOR + "\u7121\u7dda\u5145\u96fb\u4e2d"
                            : SEPARATOR + "\u6b63\u5728\u65e0\u7ebf\u5145\u7535";
                case CHARGING:
                    return traditional
                            ? SEPARATOR + "\u5145\u96fb\u4e2d"
                            : SEPARATOR + "\u6b63\u5728\u5145\u7535";
                case CHARGING_LIMITED:
                    return traditional
                            ? SEPARATOR + "\u5df2\u9650\u5236\u5145\u96fb"
                            : SEPARATOR + "\u5df2\u9650\u5236\u5145\u7535";
                case CHARGED:
                    return traditional
                            ? SEPARATOR + "\u5df2\u5145\u98fd"
                            : SEPARATOR + "\u5df2\u5145\u6ee1";
                default:
                    return "";
            }
        }
        switch (state) {
            case CHARGING_SLOWLY:
                return SEPARATOR + "Charging slowly";
            case CHARGING_RAPIDLY:
                return SEPARATOR + "Charging rapidly";
            case CHARGING_WIRELESSLY:
                return SEPARATOR + "Charging wirelessly";
            case CHARGING:
                return SEPARATOR + "Charging";
            case CHARGING_LIMITED:
                return SEPARATOR + "Charging limited";
            case CHARGED:
                return SEPARATOR + "Charged";
            default:
                return "";
        }
    }

    private static boolean isChineseLocale(Locale locale) {
        return locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
    }

    private static boolean isTraditionalChinese(Locale locale) {
        if (locale == null) {
            return false;
        }
        String script = locale.getScript();
        if ("Hant".equalsIgnoreCase(script)) {
            return true;
        }
        if ("Hans".equalsIgnoreCase(script)) {
            return false;
        }
        String country = locale.getCountry();
        return "TW".equalsIgnoreCase(country)
                || "HK".equalsIgnoreCase(country)
                || "MO".equalsIgnoreCase(country);
    }
}
