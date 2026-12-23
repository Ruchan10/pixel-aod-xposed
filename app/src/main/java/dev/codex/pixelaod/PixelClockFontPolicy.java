package dev.codex.pixelaod;

/** Pure Pixel font, morph-style, and fallback glyph-set policy. */
final class PixelClockFontPolicy {
    static final String FONT_ASSET_PATH = "fonts/GoogleSansFlex-Variable.ttf";
    static final String TABULAR_NUMBERS = "tnum";
    static final float AOD_WDTH = 85f;
    static final float AOD_WDTH_FACTOR = 0.85f;
    static final int MIN_WEIGHT = 100;
    static final int MAX_WEIGHT = 800;
    static final long FIDGET_HALF_DURATION_MS = 250L;
    static final long CHARGE_HALF_DURATION_MS = 400L;
    static final int CHARGE_WEIGHT_DELTA = 200;
    static final float FIDGET_X1 = 0.26873f;
    static final float FIDGET_Y1 = 0f;
    static final float FIDGET_X2 = 0.45042f;
    static final float FIDGET_Y2 = 1f;
    static final String LARGE_VARIATION =
            "'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    static final String SMALL_VARIATION =
            "'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0";
    static final String AOD_LARGE_VARIATION =
            "'wght' 200, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    static final String AOD_SMALL_VARIATION =
            "'wght' 200, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0";
    static final String CLASSIC_LARGE_VARIATION =
            "'wght' 450, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    static final String CLASSIC_SMALL_VARIATION =
            "'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0";
    static final String CLASSIC_AOD_LARGE_VARIATION =
            "'wght' 100, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    static final String CLASSIC_AOD_SMALL_VARIATION =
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

    static String glyphFontFeatureSettings(boolean classic) {
        return classic ? TABULAR_NUMBERS : "";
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

    static int aodWidthFor(float lockscreenWidth) {
        int clampedLockscreenWidth = Math.max(75, Math.min(125, Math.round(lockscreenWidth)));
        return Math.max(75, Math.min(125, Math.round(clampedLockscreenWidth * AOD_WDTH_FACTOR)));
    }

    static String variationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float width, float roundness) {
        return variationFor(scene, dozing, 500f, 200f, width, roundness);
    }

    static String variationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float lockscreenWeight, float aodWeight, float width, float roundness) {
        return variationFor(scene, dozing, lockscreenWeight, aodWeight, width, roundness, false);
    }

    static String variationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float lockscreenWeight, float aodWeight, float width, float roundness,
            boolean classic) {
        int clampedLockscreenWeight = Math.max(MIN_WEIGHT,
                Math.min(MAX_WEIGHT, Math.round(lockscreenWeight)));
        int clampedAodWeight = Math.max(MIN_WEIGHT,
                Math.min(MAX_WEIGHT, Math.round(aodWeight)));
        int clampedWidth = Math.max(75, Math.min(125, Math.round(width)));
        int clampedRoundness = Math.max(0, Math.min(100, Math.round(roundness)));
        PixelClockPresentationModel.Scene normalized = scene == null
                ? PixelClockPresentationModel.Scene.LARGE : scene;
        boolean large = normalized == PixelClockPresentationModel.Scene.LARGE;
        if (classic) {
            if (clampedLockscreenWeight == 500 && clampedAodWeight == 200
                    && clampedWidth == 100 && clampedRoundness == 100) {
                if (dozing) {
                    return large ? CLASSIC_AOD_LARGE_VARIATION : CLASSIC_AOD_SMALL_VARIATION;
                }
                return large ? CLASSIC_LARGE_VARIATION : CLASSIC_SMALL_VARIATION;
            }
            int baseWeight = dozing ? clampedAodWeight : clampedLockscreenWeight;
            int smallOpticalCompensation = dozing ? 80 : 50;
            int wght = large
                    ? baseWeight
                    : Math.max(MIN_WEIGHT, Math.min(MAX_WEIGHT,
                            baseWeight + smallOpticalCompensation));
            int opsz = large ? 144 : 96;
            return "'wght' " + wght
                    + ", 'wdth' " + clampedWidth
                    + ", 'ROND' " + clampedRoundness
                    + ", 'GRAD' 0, 'opsz' " + opsz + ", 'slnt' 0";
        }
        int resolvedWidth = dozing ? aodWidthFor(clampedWidth) : clampedWidth;
        if (clampedLockscreenWeight == 500 && clampedAodWeight == 200
                && clampedWidth == 100 && clampedRoundness == 100) {
            return variationFor(scene, dozing);
        }
        int wght = dozing ? clampedAodWeight : clampedLockscreenWeight;
        int opsz = large ? 144 : 96;
        return "'wght' " + wght
                + ", 'wdth' " + resolvedWidth
                + ", 'ROND' " + clampedRoundness
                + ", 'GRAD' 0, 'opsz' " + opsz + ", 'slnt' 0";
    }

    static String fidgetVariationFor(float lockscreenWeight, float width, float roundness) {
        int baseWeight = Math.max(MIN_WEIGHT, Math.min(MAX_WEIGHT, Math.round(lockscreenWeight)));
        int fidgetWeight = Math.max(100, Math.min(900,
                baseWeight > 500 ? baseWeight - 200 : baseWeight + 200));
        int baseWidth = Math.max(75, Math.min(125, Math.round(width)));
        int fidgetWidth = Math.max(75, Math.min(125,
                baseWidth > 88 ? baseWidth - 10 : baseWidth + 10));
        int clampedRoundness = Math.max(0, Math.min(100, Math.round(roundness)));
        return "'wght' " + fidgetWeight
                + ", 'wdth' " + fidgetWidth
                + ", 'ROND' " + clampedRoundness
                + ", 'GRAD' 0, 'opsz' 144, 'slnt' 0";
    }

    static boolean shouldTriggerChargeAnimation(boolean hadBaseline, boolean wasPlugged,
            boolean isPlugged) {
        return hadBaseline && !wasPlugged && isPlugged;
    }

    static String chargeVariationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float lockscreenWeight, float aodWeight, float width, float roundness) {
        return chargeVariationFor(scene, dozing, lockscreenWeight, aodWeight, width, roundness,
                false);
    }

    static String chargeVariationFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            float lockscreenWeight, float aodWeight, float width, float roundness,
            boolean classic) {
        int clampedLockscreenWeight = Math.max(MIN_WEIGHT,
                Math.min(MAX_WEIGHT, Math.round(lockscreenWeight)));
        int clampedAodWeight = Math.max(MIN_WEIGHT,
                Math.min(MAX_WEIGHT, Math.round(aodWeight)));
        int clampedWidth = Math.max(75, Math.min(125, Math.round(width)));
        int clampedRoundness = Math.max(0, Math.min(100, Math.round(roundness)));
        PixelClockPresentationModel.Scene normalized = scene == null
                ? PixelClockPresentationModel.Scene.LARGE : scene;
        boolean large = normalized == PixelClockPresentationModel.Scene.LARGE;
        int opsz = large ? 144 : 96;
        int restWeight;
        int resolvedWidth;
        if (classic) {
            int baseWeight = dozing ? clampedAodWeight : clampedLockscreenWeight;
            if (clampedLockscreenWeight == 500 && clampedAodWeight == 200
                    && clampedWidth == 100 && clampedRoundness == 100) {
                if (dozing) {
                    restWeight = large ? 100 : 180;
                } else {
                    restWeight = large ? 450 : 500;
                }
            } else {
                int smallOpticalCompensation = dozing ? 80 : 50;
                restWeight = large
                        ? baseWeight
                        : Math.max(MIN_WEIGHT, Math.min(MAX_WEIGHT,
                                baseWeight + smallOpticalCompensation));
            }
            resolvedWidth = clampedWidth;
        } else {
            restWeight = dozing ? clampedAodWeight : clampedLockscreenWeight;
            resolvedWidth = dozing ? aodWidthFor(clampedWidth) : clampedWidth;
        }
        int chargeWeight;
        if (dozing) {
            chargeWeight = restWeight + CHARGE_WEIGHT_DELTA <= 900
                    ? restWeight + CHARGE_WEIGHT_DELTA
                    : Math.max(100, restWeight - CHARGE_WEIGHT_DELTA);
        } else {
            chargeWeight = restWeight - CHARGE_WEIGHT_DELTA >= 100
                    ? restWeight - CHARGE_WEIGHT_DELTA
                    : Math.min(900, restWeight + CHARGE_WEIGHT_DELTA);
        }
        return "'wght' " + chargeWeight
                + ", 'wdth' " + resolvedWidth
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
        return metricSetFor(scene, dozing, morphRuntimeAvailable, false);
    }

    static FallbackSet metricSetFor(PixelClockPresentationModel.Scene scene, boolean dozing,
            boolean morphRuntimeAvailable, boolean classic) {
        PixelClockPresentationModel.Scene normalized = scene == null
                ? PixelClockPresentationModel.Scene.LARGE : scene;
        boolean large = normalized == PixelClockPresentationModel.Scene.LARGE;
        if (classic && morphRuntimeAvailable) {
            return large ? FallbackSet.LOCKSCREEN_LARGE : FallbackSet.LOCKSCREEN_SMALL;
        }
        if (dozing) {
            // Android 17 FlexClock condenses wdth (100 -> 85) on AOD, so glyph advances and the
            // adjacent Small Smartspace anchor must resolve against the AOD metric set in both
            // morphing and four-set modes.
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
