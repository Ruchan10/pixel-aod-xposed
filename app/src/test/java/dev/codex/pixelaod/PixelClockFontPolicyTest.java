package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockFontPolicyTest {
    @Test
    public void usesExactReferenceVariationsForAllVisualSurfaces() {
        assertEquals("'wght' 450, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false));
        assertEquals("'wght' 500, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        false));
        assertEquals("'wght' 100, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        true));
        assertEquals("'wght' 180, 'wdth' 100, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true));
    }

    @Test
    public void customWeightsWidthAndRoundnessApplyWithOpticalSmallCompensationAndClamping() {
        assertEquals(PixelClockFontPolicy.LARGE_VARIATION,
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 450f, 100f, 100f, 100f));
        assertEquals("'wght' 220, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        true, 420f, 220f, 85f, 100f));
        assertEquals("'wght' 300, 'wdth' 85, 'ROND' 100, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true, 420f, 220f, 85f, 100f));
        assertEquals("'wght' 380, 'wdth' 90, 'ROND' 50, 'GRAD' 0, 'opsz' 144, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.LARGE,
                        false, 380f, 200f, 90f, 50f));
        assertEquals("'wght' 430, 'wdth' 90, 'ROND' 50, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        false, 380f, 200f, 90f, 50f));
        assertEquals("'wght' 500, 'wdth' 125, 'ROND' 0, 'GRAD' 0, 'opsz' 96, 'slnt' 0",
                PixelClockFontPolicy.variationFor(PixelClockPresentationModel.Scene.SMALL,
                        true, 900f, 480f, 200f, -10f));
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
    public void morphRuntimeKeepsStableMetricCellsAcrossDozeWeightChanges() {
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, true, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, true, true));
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.IMMERSED, true, true));
    }

    @Test
    public void fallbackRendererStillUsesSurfaceSpecificMetricSets() {
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_LARGE,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.LARGE, true, false));
        assertEquals(PixelClockFontPolicy.FallbackSet.AOD_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, true, false));
        assertEquals(PixelClockFontPolicy.FallbackSet.LOCKSCREEN_SMALL,
                PixelClockFontPolicy.metricSetFor(
                        PixelClockPresentationModel.Scene.SMALL, false, false));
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
}
