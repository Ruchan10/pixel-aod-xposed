package dev.codex.pixelaod;

/** Pure Pixel font, morph-style, and fallback glyph-set policy. */
final class PixelClockFontPolicy {
    static final String FONT_ASSET_PATH = "fonts/GoogleSansFlex-Variable.ttf";
    static final String TABULAR_NUMBERS = "tnum";
    static final String LARGE_VARIATION =
            "'wght' 450, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    static final String SMALL_VARIATION =
            "'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0";
    static final String AOD_LARGE_VARIATION =
            "'wght' 100, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    static final String AOD_SMALL_VARIATION =
            "'wght' 180, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0";

    enum GlyphMode {
        MORPHING_LARGE,
        FOUR_SET_CROSSFADE
    }

    enum FallbackSet {
        LOCKSCREEN_LARGE,
        LOCKSCREEN_SMALL,
        AOD_LARGE,
        AOD_SMALL
    }

    private PixelClockFontPolicy() {
    }

    static String informationVariation(int weight, boolean rounded) {
        int rond = rounded ? 100 : 0;
        return "'wght' " + weight
                + ", 'wdth' 100, 'ROND' " + rond + ", 'GRAD' 0, 'opsz' 18";
    }

    static String variationFor(PixelClockPresentationModel.Scene scene, boolean dozing) {
        PixelClockPresentationModel.Scene normalized = scene == null
                ? PixelClockPresentationModel.Scene.LARGE : scene;
        if (dozing) {
            return normalized == PixelClockPresentationModel.Scene.LARGE
                    ? AOD_LARGE_VARIATION : AOD_SMALL_VARIATION;
        }
        return normalized == PixelClockPresentationModel.Scene.LARGE
                ? LARGE_VARIATION : SMALL_VARIATION;
    }

    static String variationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float width, float roundness) {
        return variationFor(scene, dozing, 450f, 100f, width, roundness);
    }

    static String variationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float lockscreenWeight, float aodWeight, float width, float roundness) {
        int clampedLockscreenWeight = Math.max(100, Math.min(500, Math.round(lockscreenWeight)));
        int clampedAodWeight = Math.max(100, Math.min(500, Math.round(aodWeight)));
        int clampedWidth = Math.max(75, Math.min(125, Math.round(width)));
        int clampedRoundness = Math.max(0, Math.min(100, Math.round(roundness)));
        if (clampedLockscreenWeight == 450 && clampedAodWeight == 100
                && clampedWidth == 100 && clampedRoundness == 100) {
            return variationFor(scene, dozing);
        }
        PixelClockPresentationModel.Scene normalized = scene == null
                ? PixelClockPresentationModel.Scene.LARGE : scene;
        boolean large = normalized == PixelClockPresentationModel.Scene.LARGE;
        int baseWeight = dozing ? clampedAodWeight : clampedLockscreenWeight;
        int smallOpticalCompensation = dozing ? 80 : 50;
        int wght = large
                ? baseWeight
                : Math.max(100, Math.min(500, baseWeight + smallOpticalCompensation));
        int opsz = large ? 144 : 96;
        return "'wght' " + wght
                + ", 'wdth' " + clampedWidth
                + ", 'ROND' " + clampedRoundness
                + ", 'GRAD' 0, 'opsz' " + opsz + ", 'slnt' 0";
    }

    static GlyphMode glyphMode(PixelClockPresentationModel.Scene scene, boolean dozing,
            boolean runtimeAvailable) {
        return runtimeAvailable
                ? GlyphMode.MORPHING_LARGE : GlyphMode.FOUR_SET_CROSSFADE;
    }

    static FallbackSet metricSetFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            boolean morphRuntimeAvailable) {
        PixelClockPresentationModel.Scene normalized = scene == null
                ? PixelClockPresentationModel.Scene.LARGE : scene;
        boolean large = normalized == PixelClockPresentationModel.Scene.LARGE;
        if (morphRuntimeAvailable) {
            // One persistent TextAnimator glyph set must keep stable advance cells across a
            // weight-only LS-to-AOD handoff. Scene-size changes still select the other metric set.
            return large ? FallbackSet.LOCKSCREEN_LARGE : FallbackSet.LOCKSCREEN_SMALL;
        }
        if (dozing) {
            return large ? FallbackSet.AOD_LARGE : FallbackSet.AOD_SMALL;
        }
        return large ? FallbackSet.LOCKSCREEN_LARGE : FallbackSet.LOCKSCREEN_SMALL;
    }

    static boolean fallbackSetVisible(FallbackSet set,
            PixelClockPresentationModel.Scene scene, boolean dozing) {
        if (set == null) {
            return false;
        }
        boolean large = scene == PixelClockPresentationModel.Scene.LARGE;
        switch (set) {
            case LOCKSCREEN_LARGE:
                return !dozing && large;
            case LOCKSCREEN_SMALL:
                return !dozing && !large;
            case AOD_LARGE:
                return dozing && large;
            case AOD_SMALL:
                return dozing && !large;
            default:
                return false;
        }
    }

    static MorphStyleSpec morphStyle(PixelClockPresentationModel.Scene scene, boolean dozing,
            int color, boolean animate, long durationMillis) {
        return new MorphStyleSpec(variationFor(scene, dozing), color, animate,
                durationMillis);
    }

    static final class MorphStyleSpec {
        private final String variation;
        private final int color;
        private final boolean animate;
        private final long durationMillis;

        MorphStyleSpec(String variation, int color, boolean animate, long durationMillis) {
            this.variation = variation;
            this.color = color;
            this.animate = animate;
            this.durationMillis = durationMillis;
        }

        String variation() {
            return variation;
        }

        int color() {
            return color;
        }

        boolean animate() {
            return animate;
        }

        long durationMillis() {
            return durationMillis;
        }

        float interpolatorX1() {
            return PixelClockPresentationModel.MOTION_X1;
        }

        float interpolatorY1() {
            return PixelClockPresentationModel.MOTION_Y1;
        }

        float interpolatorX2() {
            return PixelClockPresentationModel.MOTION_X2;
        }

        float interpolatorY2() {
            return PixelClockPresentationModel.MOTION_Y2;
        }
    }
}
