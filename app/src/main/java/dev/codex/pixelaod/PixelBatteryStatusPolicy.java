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
    private static final int DEFAULT_CHARGING_VOLTAGE_MICROVOLTS = 5_000_000;

    enum State {
        NONE,
        CHARGING_SLOWLY,
        CHARGING,
        CHARGING_RAPIDLY,
        CHARGING_WIRELESSLY,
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
        boolean connected = plugged != 0;
        if (!connected) {
            return State.NONE;
        }
        if (status == BatteryManager.BATTERY_STATUS_FULL
                || (levelPercent >= 100 && status == BatteryManager.BATTERY_STATUS_NOT_CHARGING)) {
            return State.CHARGED;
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
        if (state == null || state == State.NONE) {
            return "";
        }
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
