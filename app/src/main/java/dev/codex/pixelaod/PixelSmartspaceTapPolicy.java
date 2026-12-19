package dev.codex.pixelaod;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.AlarmClock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure gesture validation, target classification, and launch-intent resolution for interactive
 * lockscreen Smartspace tap actions.
 */
final class PixelSmartspaceTapPolicy {
    static final long MAX_TAP_DURATION_MS = 450L;
    static final long DEBOUNCE_MS = 400L;
    static final float DEFAULT_SLOP_PX = 24f;

    private static final List<String> WEATHER_PACKAGES_BREEZY_FIRST =
            Collections.unmodifiableList(Arrays.asList(
                    "org.breezyweather",
                    "net.oneplus.weather",
                    "com.coloros.weather2",
                    "com.coloros.weather"
            ));

    private static final List<String> WEATHER_PACKAGES_SYSTEM_FIRST =
            Collections.unmodifiableList(Arrays.asList(
                    "net.oneplus.weather",
                    "com.coloros.weather2",
                    "com.coloros.weather",
                    "org.breezyweather"
            ));

    private static final List<String> CALENDAR_PACKAGES =
            Collections.unmodifiableList(Arrays.asList(
                    "com.google.android.calendar",
                    "com.oplus.calendar",
                    "com.coloros.calendar",
                    "com.oneplus.calendar",
                    "com.android.calendar"
            ));

    private static final List<String> ALARM_PACKAGES =
            Collections.unmodifiableList(Arrays.asList(
                    "com.oneplus.deskclock",
                    "com.coloros.alarmclock",
                    "com.oplus.alarmclock",
                    "com.google.android.deskclock",
                    "com.android.deskclock"
            ));

    enum Target {
        NONE,
        CLOCK,
        DATE,
        WEATHER,
        ALARM,
        CONTEXTUAL_FLASHLIGHT,
        CONTEXTUAL_CALENDAR,
        CONTEXTUAL_WEATHER
    }

    private PixelSmartspaceTapPolicy() {
    }

    static Target resolveContextualTarget(ContextualAtAGlanceCard.Kind kind) {
        if (kind == null) {
            return Target.NONE;
        }
        switch (kind) {
            case FLASHLIGHT:
                return Target.CONTEXTUAL_FLASHLIGHT;
            case CALENDAR_EVENT:
                return Target.CONTEXTUAL_CALENDAR;
            case WEATHER_ALERT:
            case WEATHER_FORECAST:
                return Target.CONTEXTUAL_WEATHER;
            case NATIVE_SMARTSPACE:
            case NONE:
            default:
                return Target.NONE;
        }
    }

    static boolean isValidTapGesture(float downX, float downY, float upX, float upY,
            long downTimeMs, long upTimeMs, float touchSlopPx,
            boolean multiTouch, boolean cancelled) {
        if (cancelled || multiTouch) {
            return false;
        }
        long duration = upTimeMs - downTimeMs;
        if (duration < 0L || duration > MAX_TAP_DURATION_MS) {
            return false;
        }
        float slop = touchSlopPx > 0f ? touchSlopPx : DEFAULT_SLOP_PX;
        float dx = upX - downX;
        float dy = upY - downY;
        return (dx * dx + dy * dy) <= (slop * slop);
    }

    static boolean isDebounced(long lastTriggerMs, long nowMs) {
        return lastTriggerMs > 0L && nowMs >= lastTriggerMs
                && (nowMs - lastTriggerMs) < DEBOUNCE_MS;
    }

    static boolean requiresActivityLaunch(Target target) {
        return target != null && target != Target.NONE && target != Target.CONTEXTUAL_FLASHLIGHT;
    }

    static List<String> preferredWeatherPackages(String weatherDataSource) {
        if (PixelAodSettings.WEATHER_DATA_SOURCE_SYSTEM.equals(weatherDataSource)) {
            return WEATHER_PACKAGES_SYSTEM_FIRST;
        }
        return WEATHER_PACKAGES_BREEZY_FIRST;
    }

    static List<String> preferredCalendarPackages() {
        return CALENDAR_PACKAGES;
    }

    static List<String> preferredCalendarPackages(String preferredPackage) {
        if (preferredPackage == null || preferredPackage.trim().isEmpty()) {
            return CALENDAR_PACKAGES;
        }
        String trimmed = preferredPackage.trim();
        ArrayList<String> ordered = new ArrayList<>(CALENDAR_PACKAGES.size() + 1);
        ordered.add(trimmed);
        for (String pkg : CALENDAR_PACKAGES) {
            if (!trimmed.equals(pkg)) {
                ordered.add(pkg);
            }
        }
        return Collections.unmodifiableList(ordered);
    }

    static List<String> preferredAlarmPackages() {
        return ALARM_PACKAGES;
    }

    static Intent buildLaunchIntent(Context context, Target target, String weatherDataSource) {
        return buildLaunchIntent(context, target, weatherDataSource, null);
    }

    static Intent buildLaunchIntent(Context context, Target target, String weatherDataSource,
            String preferredCalendarPackage) {
        if (context == null || !requiresActivityLaunch(target)) {
            return null;
        }
        PackageManager pm = context.getPackageManager();
        if (pm == null) {
            return null;
        }
        Intent intent = null;
        switch (target) {
            case CLOCK:
                intent = firstLaunchIntent(pm, preferredAlarmPackages());
                if (intent == null) {
                    Intent alarms = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
                    if (alarms.resolveActivity(pm) != null) {
                        intent = alarms;
                    }
                }
                break;
            case DATE:
            case CONTEXTUAL_CALENDAR:
                intent = firstLaunchIntent(pm, preferredCalendarPackages(preferredCalendarPackage));
                if (intent == null) {
                    try {
                        Intent selector = Intent.makeMainSelectorActivity(
                                Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR);
                        if (selector.resolveActivity(pm) != null) {
                            intent = selector;
                        }
                    } catch (Throwable ignored) {
                    }
                }
                if (intent == null) {
                    intent = new Intent(Intent.ACTION_VIEW,
                            Uri.parse("content://com.android.calendar/time/"
                                    + System.currentTimeMillis()));
                }
                break;
            case WEATHER:
            case CONTEXTUAL_WEATHER:
                intent = firstLaunchIntent(pm, preferredWeatherPackages(weatherDataSource));
                break;
            case ALARM:
                intent = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
                if (intent.resolveActivity(pm) == null) {
                    intent = firstLaunchIntent(pm, preferredAlarmPackages());
                }
                break;
            case CONTEXTUAL_FLASHLIGHT:
            case NONE:
            default:
                return null;
        }
        if (intent == null) {
            return null;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return intent;
    }

    private static Intent firstLaunchIntent(PackageManager pm, List<String> packages) {
        for (String pkg : packages) {
            try {
                Intent candidate = pm.getLaunchIntentForPackage(pkg);
                if (candidate != null) {
                    return candidate;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }
}
