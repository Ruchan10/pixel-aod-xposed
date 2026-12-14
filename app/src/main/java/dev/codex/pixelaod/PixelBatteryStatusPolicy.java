package dev.codex.pixelaod;

import android.os.BatteryManager;

import java.util.Locale;

/** Maps Android/OPlus battery broadcasts to the AOD battery status label. */
final class PixelBatteryStatusPolicy {
    enum State {
        NONE,
        CHARGING,
        CHARGED
    }

    private PixelBatteryStatusPolicy() {
    }

    static State resolve(int levelPercent, int plugged, int status) {
        boolean connected = plugged != 0;
        if (!connected) {
            return State.NONE;
        }
        if (status == BatteryManager.BATTERY_STATUS_FULL
                || (levelPercent >= 100 && status == BatteryManager.BATTERY_STATUS_NOT_CHARGING)) {
            return State.CHARGED;
        }
        if (status == BatteryManager.BATTERY_STATUS_CHARGING) {
            return State.CHARGING;
        }
        return State.NONE;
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
            if (state == State.CHARGING) {
                return traditional ? " \u00b7 \u5145\u96fb\u4e2d" : " \u00b7 \u6b63\u5728\u5145\u7535";
            }
            if (state == State.CHARGED) {
                return traditional ? " \u00b7 \u5df2\u5145\u98fd" : " \u00b7 \u5df2\u5145\u6ee1";
            }
            return "";
        }
        if (state == State.CHARGING) {
            return " \u00b7 Charging";
        }
        if (state == State.CHARGED) {
            return " \u00b7 Charged";
        }
        return "";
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
