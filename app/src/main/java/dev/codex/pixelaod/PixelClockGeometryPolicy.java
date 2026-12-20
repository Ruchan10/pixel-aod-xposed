package dev.codex.pixelaod;

/**
 * Literal, host-independent geometry contract for the Pixel clock surfaces.
 */
public final class PixelClockGeometryPolicy {
    public static final float WDTH = 100f;
    public static final float AOD_WDTH = 85f;
    public static final float ROND = 100f;
    public static final float GRAD = 0f;
    public static final float SLNT = 0f;

    public static final float INFO_CENTER_RATIO = .75f;
    public static final float LOCKSCREEN_INFO_X_DP = -24f;
    public static final float AOD_INFO_X_DP = -22f;
    public static final float INFO_Y_RATIO = .060f;
    // Vertically centers the 2-line Date/Weather stack on the 0.435x Small Clock (equal cutout-lock-clock gap).
    public static final float INFO_Y_OFFSET_DP = 41f;
    public static final float DATE_WEATHER_GAP_DP = 4f;
    public static final float COMPACT_CLOCK_INFO_MIN_GAP_DP = 10f;
    public static final float WEATHER_ICON_SLOT_DP = 20f;
    public static final float WEATHER_ICON_CONTENT_INSET_DP = 2f;
    public static final float WEATHER_ICON_GAP_DP = 4f;
    public static final float PARTIAL_CONTENT_TOP_RATIO = .242f;
    public static final float PARTIAL_MEDIA_TOP_RATIO = .222f;
    public static final float PARTIAL_CONTENT_X_DP = 32f;
    public static final float SMALL_CONTENT_TOP_GAP_DP = 56f;
    // Baseline gap below raised Android 17 compact clock so default 16 dp lands cards at ~22.2%.
    public static final float LOCKSCREEN_NOTIFICATION_STACK_BASE_GAP_DP = 27f;
    public static final float LARGE_DIGIT_MIN_PAIR_GAP_DP = 5.5f;
    public static final float LARGE_DIGIT_VERTICAL_BUFFER_DP = 8f;
    /** Android 17 Small Clock keeps zero vertical shift between Lockscreen and AOD. */
    public static final float AOD_SMALL_VERTICAL_SHIFT_DP = 0f;
    /** Classic Small AOD shifts the upper stack 16 dp upward from lockscreen baseline. */
    public static final float CLASSIC_AOD_SMALL_VERTICAL_SHIFT_DP = -16f;
    /** Painted compact clock edge shares the contextual/media/notification content column. */
    public static final float AOD_SMALL_PAINTED_LEADING_DP = PARTIAL_CONTENT_X_DP;
    /** Classic lower compact anchors used in Classic style or when raising notifications is off. */
    public static final float CLASSIC_SMALL_TOP_RATIO = .130f;
    public static final float CLASSIC_SMALL_TOP_DP = 26f;
    public static final float CLASSIC_INFO_Y_RATIO = .144f;
    public static final float CLASSIC_INFO_Y_OFFSET_DP = 35f;
    // Lower compact info anchor for Android 17 0.435x Small Clock when raising notifications is off.
    public static final float LOWER_INFO_Y_RATIO = CLASSIC_SMALL_TOP_RATIO;
    public static final float LOWER_INFO_Y_OFFSET_DP = 50f;
    public static final float CLASSIC_PARTIAL_CONTENT_TOP_RATIO = .255f;
    public static final float MEDIA_TO_NOTIFICATION_GAP_DP = 48f;
    public static final float NOTIFICATION_ICON_SIZE_DP = 16.5f;
    public static final float NOTIFICATION_ICON_GAP_DP = 10f;
    public static final float NOTIFICATION_OVERFLOW_GAP_DP = 10f;
    public static final float NOTIFICATION_OVERFLOW_DOT_SIZE_DP = 4f;
    public static final int MAX_NOTIFICATION_ICONS = 5;
    public static final int BURN_IN_X_PERIOD_MINUTES = 83;
    public static final int BURN_IN_Y_PERIOD_MINUTES = 521;
    public static final float BATTERY_BURN_IN_X_SCALE = .75f;
    public static final float BATTERY_BURN_IN_Y_SCALE = .5f;
    public static final float BATTERY_BOTTOM_MARGIN_DP = 32f;

    public enum Surface {
        LS_LARGE,
        AOD_LARGE,
        LS_SMALL,
        AOD_SMALL,
        LS_IMMERSED
    }

    public static final class SurfaceTarget {
        public final float baseWidthRatio;
        public final float topRatio;
        public final float topDp;
        public final float scale;
        public final float centerRatio;
        public final float centerDp;
        public final float weight;
        public final float opsz;
        public final float trackingFactor;
        public final float textRatio;
        public final float infoYRatio;
        public final float wdth;
        public final float rond;
        public final float grad;
        public final float slnt;
        public final boolean burnInEnabled;

        private SurfaceTarget(float baseWidthRatio, float topRatio, float topDp,
                float scale, float centerRatio, float centerDp, float weight,
                float opsz, float trackingFactor, float textRatio, float infoYRatio,
                float wdth, boolean burnInEnabled) {
            this.baseWidthRatio = baseWidthRatio;
            this.topRatio = topRatio;
            this.topDp = topDp;
            this.scale = scale;
            this.centerRatio = centerRatio;
            this.centerDp = centerDp;
            this.weight = weight;
            this.opsz = opsz;
            this.trackingFactor = trackingFactor;
            this.textRatio = textRatio;
            this.infoYRatio = infoYRatio;
            this.wdth = wdth;
            this.rond = ROND;
            this.grad = GRAD;
            this.slnt = SLNT;
            this.burnInEnabled = burnInEnabled;
        }
    }

    public static final SurfaceTarget LS_LARGE = new SurfaceTarget(
            .47f, .255f, 0f, 1.0f, 0f, 0f, 500f, 144f, 0f,
            0f, 0f, WDTH, false);
    public static final SurfaceTarget AOD_LARGE = new SurfaceTarget(
            .47f, .255f, 0f, .86f, 0f, 0f, 200f, 144f, 0f,
            0f, 0f, AOD_WDTH, true);
    public static final SurfaceTarget LS_LARGE_CLASSIC = new SurfaceTarget(
            .47f, .215f, -10f, 1.0f, 0f, 0f, 450f, 144f, -.07f,
            0f, 0f, WDTH, false);
    public static final SurfaceTarget AOD_LARGE_CLASSIC = new SurfaceTarget(
            .47f, .215f, -24f, .9f, 0f, 0f, 100f, 144f, -.06f,
            0f, 0f, WDTH, true);
    public static final SurfaceTarget LS_SMALL = new SurfaceTarget(
            0f, .060f, 17f, .435f, .285f, 12f, 500f, 96f, -.09f,
            0f, 0f, WDTH, false);
    public static final SurfaceTarget AOD_SMALL = new SurfaceTarget(
            0f, .060f, 17f + AOD_SMALL_VERTICAL_SHIFT_DP, .435f, .285f, 10f, 200f, 96f, -.09f,
            0f, 0f, AOD_WDTH, true);
    public static final SurfaceTarget LS_SMALL_LOWER = new SurfaceTarget(
            0f, CLASSIC_SMALL_TOP_RATIO, CLASSIC_SMALL_TOP_DP, .435f, .285f, 12f,
            500f, 96f, -.09f, 0f, 0f, WDTH, false);
    public static final SurfaceTarget AOD_SMALL_LOWER = new SurfaceTarget(
            0f, CLASSIC_SMALL_TOP_RATIO, CLASSIC_SMALL_TOP_DP + AOD_SMALL_VERTICAL_SHIFT_DP,
            .435f, .285f, 10f, 200f, 96f, -.09f, 0f, 0f, AOD_WDTH, true);
    public static final SurfaceTarget LS_SMALL_CLASSIC = new SurfaceTarget(
            0f, CLASSIC_SMALL_TOP_RATIO, CLASSIC_SMALL_TOP_DP, .395f, .285f, 12f,
            500f, 96f, -.09f, 0f, 0f, WDTH, false);
    public static final SurfaceTarget AOD_SMALL_CLASSIC = new SurfaceTarget(
            0f, CLASSIC_SMALL_TOP_RATIO,
            CLASSIC_SMALL_TOP_DP + CLASSIC_AOD_SMALL_VERTICAL_SHIFT_DP,
            .395f, .285f, 10f, 180f, 96f, -.09f, 0f, 0f, WDTH, true);
    public static final SurfaceTarget LS_IMMERSED = new SurfaceTarget(
            0f, .072f, 30f, .32978722f, .25f, 8f, 500f, 96f, -.09f,
            .155f, .09f, WDTH, false);

    static float resolveLargeDigitCellWidth(float maxActiveDigitInkWidth,
            float rowOneInkPairWidth, float rowTwoInkPairWidth, float minimumPairGap) {
        float safeMaxDigit = Math.max(0f, maxActiveDigitInkWidth);
        float maxPairSum = Math.max(Math.max(0f, rowOneInkPairWidth),
                Math.max(0f, rowTwoInkPairWidth));
        float minCellFromPairs = maxPairSum * 0.5f + Math.max(0f, minimumPairGap);
        return Math.max(safeMaxDigit, minCellFromPairs);
    }

    static float resolveCompactInformationStart(float centeredStart, float clockRight,
            float minimumGap, float maximumStart) {
        float requiredStart = Math.max(centeredStart, clockRight + Math.max(0f, minimumGap));
        float safeMaximumStart = Math.max(centeredStart, maximumStart);
        return Math.min(requiredStart, safeMaximumStart);
    }

    /**
     * Aligns the compact AOD clock's painted start edge to the shared AOD content column.
     * The caller supplies the optical glyph inset separately so the target remains stable across
     * the AOD variable-font weight change and mirrors correctly for RTL.
     */
    static float resolveCompactAodClockAlignmentShift(float containerWidth, float clockLeft,
            float clockRight, float paintedLeadingInset, float targetPaintedLeading,
            boolean rtl) {
        float safeInset = Math.max(0f, paintedLeadingInset);
        float safeTarget = Math.max(0f, targetPaintedLeading);
        if (!rtl) {
            return safeTarget - safeInset - clockLeft;
        }
        float desiredClockRight = Math.max(0f, containerWidth) - safeTarget + safeInset;
        return desiredClockRight - clockRight;
    }

    private PixelClockGeometryPolicy() {
    }

    public static SurfaceTarget target(Surface surface) {
        return target(surface, false);
    }

    public static SurfaceTarget target(Surface surface, boolean classic) {
        if (surface == null) {
            throw new IllegalArgumentException("surface must not be null");
        }
        switch (surface) {
            case LS_LARGE:
                return classic ? LS_LARGE_CLASSIC : LS_LARGE;
            case AOD_LARGE:
                return classic ? AOD_LARGE_CLASSIC : AOD_LARGE;
            case LS_SMALL:
                return classic ? LS_SMALL_CLASSIC : LS_SMALL;
            case AOD_SMALL:
                return classic ? AOD_SMALL_CLASSIC : AOD_SMALL;
            case LS_IMMERSED:
                return LS_IMMERSED;
            default:
                throw new IllegalArgumentException("Unsupported surface: " + surface);
        }
    }
}
