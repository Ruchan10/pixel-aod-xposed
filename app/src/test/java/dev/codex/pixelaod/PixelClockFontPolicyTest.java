package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockFontPolicyTest {
    @Test
    public void usesAndroid17FlexClockVariationsForAllVisualSurfaces() {
        assertEquals("'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false));
        assertEquals("'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        false));
        assertEquals("'wght' 200, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        true));
        assertEquals("'wght' 200, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true));
    }

    @Test
    public void customWeightsWidthAndRoundnessApplyWithAodWidthCondensationAndClamping() {
        assertEquals(PixelClockFontPolicy.LARGE_VARIATION,
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 500f, 200f, 100f, 100f));
        assertEquals("'wght' 220, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        true, 420f, 220f, 100f, 100f));
        assertEquals("'wght' 220, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true, 420f, 220f, 100f, 100f));
        assertEquals("'wght' 380, 'wdth' 90, 'ROND' 50, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 380f, 200f, 90f, 50f));
        assertEquals("'wght' 380, 'wdth' 90, 'ROND' 50, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        false, 380f, 200f, 90f, 50f));
        assertEquals("'wght' 700, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 700f, 200f, 100f, 100f));
        assertEquals("'wght' 480, 'wdth' 106, 'ROND' 0, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true, 900f, 480f, 200f, -10f));
    }

    @Test
    public void fidgetVariationThickensDefaultWeightAndInvertsAboveMidpoint() {
        assertEquals("'wght' 700, 'wdth' 90, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.fidgetVariationFor(500f, 100f, 100f));
        assertEquals("'wght' 500, 'wdth' 90, 'ROND' 80, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.fidgetVariationFor(700f, 80f, 80f));
    }

    @Test
    public void chargeVariationBreathesWeightBy200WithoutChangingWidthOrRoundness() {
        assertEquals(400L, PixelClockFontPolicy.CHARGE_HALF_DURATION_MS);
        assertEquals("'wght' 300, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.chargeVariationFor(
                        PixelClockPresentationModel.Scene.LARGE, false, 500f, 200f, 100f, 100f));
        assertEquals("'wght' 400, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.chargeVariationFor(
                        PixelClockPresentationModel.Scene.LARGE, true, 500f, 200f, 100f, 100f));
        assertEquals("'wght' 400, 'wdth' 85, 'ROND' 80, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.chargeVariationFor(
                        PixelClockPresentationModel.Scene.SMALL, true, 500f, 200f, 100f, 80f));
        // Light lockscreen weight breathes thicker instead of underflowing below 100.
        assertEquals("'wght' 400, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.chargeVariationFor(
                        PixelClockPresentationModel.Scene.LARGE, false, 200f, 200f, 100f, 100f));
        // Heavy AOD weight breathes lighter instead of overflowing above 900.
        assertEquals("'wght' 600, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.chargeVariationFor(
                        PixelClockPresentationModel.Scene.LARGE, true, 500f, 800f, 100f, 100f));
        // Classic style preserves wdth 100 on AOD.
        assertEquals("'wght' 300, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.chargeVariationFor(
                        PixelClockPresentationModel.Scene.LARGE, true, 500f, 200f, 100f, 100f,
                        true));
    }

    @Test
    public void chargeAnimationTriggersOnlyOnUnpluggedToPluggedTransitionAfterBaseline() {
        assertFalse(PixelClockFontPolicy.shouldTriggerChargeAnimation(false, false, true));
        assertFalse(PixelClockFontPolicy.shouldTriggerChargeAnimation(true, true, true));
        assertFalse(PixelClockFontPolicy.shouldTriggerChargeAnimation(true, true, false));
        assertTrue(PixelClockFontPolicy.shouldTriggerChargeAnimation(true, false, true));
    }

    @Test
    public void informationVariationKeepsDefaultTextSquareButAllowsRoundedDateWeather() {
        assertEquals("'wght' 500, 'wdth' 100, 'ROND' 0, 'GRAD' 0, 'opsz' 18",
                PixelClockFontPolicy.informationVariation(500, false));
        assertEquals("'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 18",
                PixelClockFontPolicy.informationVariation(500, true));
    }

    @Test
    public void morphStyleCarriesVariationColorAnimationAndDuration() {
        PixelClockFontPolicy.MorphStyleSpec style = PixelClockFontPolicy.morphStyle(
                PixelClockPresentationModel.Scene.LARGE, false, 0x00112233, true, 550L);

        assertEquals(PixelClockFontPolicy.variationFor(
                PixelClockPresentationModel.Scene.LARGE, false), style.variation());
        assertEquals(0x00112233, style.color());
        assertTrue(style.animate());
        assertEquals(550L, style.durationMillis());
        assertEquals(0.2f, style.interpolatorX1(), 0f);
        assertEquals(1f, style.interpolatorY2(), 0f);
    }

    @Test
    public void runtimeUsesSingleMorphingLargeSetForEveryVisualState() {
        assertEquals(PixelClockFontPolicy.GlyphMode.MORPHING_LARGE,
                PixelClockFontPolicy.glyphMode(
                        PixelClockPresentationModel.Scene.LARGE, false, true));
        assertEquals(PixelClockFontPolicy.GlyphMode.MORPHING_LARGE,
                PixelClockFontPolicy.glyphMode(
                        PixelClockPresentationModel.Scene.SMALL, false, true));
        assertEquals(PixelClockFontPolicy.GlyphMode.MORPHING_LARGE,
                PixelClockFontPolicy.glyphMode(
                        PixelClockPresentationModel.Scene.LARGE, true, true));
        assertEquals(PixelClockFontPolicy.GlyphMode.MORPHING_LARGE,
                PixelClockFontPolicy.glyphMode(
                        PixelClockPresentationModel.Scene.SMALL, true, true));
    }

    @Test
    public void morphAndFallbackRuntimesSelectAodMetricCellsForCondensedWdth85() {
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, true, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, true, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, false, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, false, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, true, false));
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, true, false));
    }

    @Test
    public void runtimeUnavailableUsesFourSetFallbackVisibility() {
        assertEquals(PixelClockFontPolicy.GlyphMode.FOUR_SET_CROSSFADE,
                PixelClockFontPolicy.glyphMode(
                        PixelClockPresentationModel.Scene.LARGE, false, false));
        assertTrue(PixelClockFontPolicy.fallbackSetVisible(
                PixelClockFontPolicy.FallbackSet.LOCKSCREEN_LARGE,
                PixelClockPresentationModel.Scene.LARGE, false));
        assertFalse(PixelClockFontPolicy.fallbackSetVisible(
                PixelClockFontPolicy.FallbackSet.LOCKSCREEN_LARGE,
                PixelClockPresentationModel.Scene.SMALL, false));
        assertTrue(PixelClockFontPolicy.fallbackSetVisible(
                PixelClockFontPolicy.FallbackSet.AOD_SMALL,
                PixelClockPresentationModel.Scene.SMALL, true));
    }

    @Test
    public void classicVariationsKeepWdth100OnAodAndApplySmallOpticalCompensation() {
        assertEquals(PixelClockFontPolicy.CLASSIC_LARGE_VARIATION,
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 500f, 200f, 100f, 100f, true));
        assertEquals(PixelClockFontPolicy.CLASSIC_SMALL_VARIATION,
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        false, 500f, 200f, 100f, 100f, true));
        assertEquals(PixelClockFontPolicy.CLASSIC_AOD_LARGE_VARIATION,
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        true, 500f, 200f, 100f, 100f, true));
        assertEquals(PixelClockFontPolicy.CLASSIC_AOD_SMALL_VARIATION,
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true, 500f, 200f, 100f, 100f, true));
        assertEquals("'wght' 420, 'wdth' 95, 'ROND' 80, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 420f, 160f, 95f, 80f, true));
        assertEquals("'wght' 470, 'wdth' 95, 'ROND' 80, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        false, 420f, 160f, 95f, 80f, true));
        assertEquals("'wght' 160, 'wdth' 95, 'ROND' 80, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        true, 420f, 160f, 95f, 80f, true));
        assertEquals("'wght' 240, 'wdth' 95, 'ROND' 80, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true, 420f, 160f, 95f, 80f, true));
    }

    @Test
    public void classicMorphRuntimeUsesLockscreenMetricCellsForUncondensedAod() {
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, true, true, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, true, true, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, true, false, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, true, false, true));
    }
}
