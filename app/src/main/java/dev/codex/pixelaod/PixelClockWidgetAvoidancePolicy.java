package dev.codex.pixelaod;

import java.util.Locale;

/**
 * Pure geometry and view-matching rules to prevent the large lockscreen clock and date row
 * from colliding with ColorOS / OPlus lockscreen widgets placed below the clock.
 */
final class PixelClockWidgetAvoidancePolicy {
    static final float MIN_WIDGET_TOP_RATIO = 0.42f;
    static final float MAX_WIDGET_TOP_RATIO = 0.78f;
    static final float UDFPS_MIN_TOP_RATIO = 0.55f;
    static final float UDFPS_MAX_TOP_RATIO = 0.90f;
    static final float MIN_CLOCK_TOP_DP = 96f;
    static final float WIDGET_CLEARANCE_DP = 16f;
    static final float UDFPS_CLEARANCE_DP = 18f;

    private PixelClockWidgetAvoidancePolicy() {
    }

    static boolean isLockscreenWidgetCandidate(String className, String idName) {
        String cls = className == null ? "" : className.toLowerCase(Locale.US);
        String id = idName == null ? "" : idName.toLowerCase(Locale.US);
        String combined = cls + " " + id;
        if (combined.trim().isEmpty()) {
            return false;
        }
        if (combined.contains("pixelaod")
                || combined.contains("security")
                || combined.contains("bouncer")
                || combined.contains("keyboard")
                || combined.contains("pin")
                || combined.contains("password")
                || combined.contains("editinput")
                || combined.contains("affordance")
                || combined.contains("fingerprint")
                || combined.contains("udfps")) {
            return false;
        }
        return combined.contains("widgetplugin")
                || combined.contains("keyguardstylewidget")
                || combined.contains("keyguard_style_widget")
                || combined.contains("oplus_keyguard_widget")
                || combined.contains("lockscreen_widget");
    }

    static float resolveVerticalShiftUpPx(
            float hostHeightPx,
            float clockTopPx,
            float dateBottomPx,
            float widgetTopPx,
            float minClockTopPx,
            float clearancePx) {
        return resolveBottomClearanceShiftUpPx(
                hostHeightPx, clockTopPx, dateBottomPx, widgetTopPx,
                MIN_WIDGET_TOP_RATIO, MAX_WIDGET_TOP_RATIO, minClockTopPx, clearancePx);
    }

    static float resolveBottomClearanceShiftUpPx(
            float hostHeightPx,
            float clockTopPx,
            float stackBottomPx,
            float obstacleTopPx,
            float minObstacleTopRatio,
            float maxObstacleTopRatio,
            float minClockTopPx,
            float clearancePx) {
        if (hostHeightPx <= 0f || Float.isNaN(obstacleTopPx) || obstacleTopPx <= 0f) {
            return 0f;
        }
        float minBand = hostHeightPx * minObstacleTopRatio;
        float maxBand = hostHeightPx * maxObstacleTopRatio;
        if (obstacleTopPx < minBand || obstacleTopPx > maxBand) {
            return 0f;
        }
        float overlap = (stackBottomPx + Math.max(0f, clearancePx)) - obstacleTopPx;
        if (overlap <= 0f) {
            return 0f;
        }
        float maxShift = Math.max(0f, clockTopPx - Math.max(0f, minClockTopPx));
        return Math.min(overlap, maxShift);
    }
}
