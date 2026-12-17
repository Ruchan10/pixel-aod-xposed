package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockContextualLayoutPolicyTest {
    @Test
    public void contextualSurfaceIsEnabledOnLockscreenAndAodExceptImmersed() {
        assertTrue(PixelClockContextualLayoutPolicy.contextualSurfaceEnabled(true));
        assertTrue(PixelClockContextualLayoutPolicy.contextualSurfaceEnabled(false));
        assertTrue(PixelClockContextualLayoutPolicy.contextualSurfaceEnabled(
                false, PixelClockPresentationModel.Scene.SMALL));
        assertTrue(PixelClockContextualLayoutPolicy.contextualSurfaceEnabled(
                false, PixelClockPresentationModel.Scene.LARGE));
        assertFalse(PixelClockContextualLayoutPolicy.contextualSurfaceEnabled(
                false, PixelClockPresentationModel.Scene.IMMERSED));
    }

    @Test
    public void largeContextualRowCentersOnDisplay() {
        assertEquals(410f, PixelClockContextualLayoutPolicy.largeContextualStart(
                1000f, 180f), 0.001f);
        assertEquals(0f, PixelClockContextualLayoutPolicy.largeContextualStart(
                120f, 180f), 0.001f);
    }

    @Test
    public void largeContextualRowCentersOnlyDisplayedForecast() {
        assertEquals(410f, PixelClockContextualLayoutPolicy.largeContextualStartForDisplayedCard(
                1000f, 180f, 24f, true), 0.001f);
        assertEquals(24f, PixelClockContextualLayoutPolicy.largeContextualStartForDisplayedCard(
                1000f, 180f, 24f, false), 0.001f);
    }

    @Test
    public void largeContextualRowUsesVisibleContentInsteadOfExpandedRowWidth() {
        assertEquals(180f, PixelClockContextualLayoutPolicy.visibleContentWidth(
                140f, true, 40f, 840f), 0.001f);
        assertEquals(140f, PixelClockContextualLayoutPolicy.visibleContentWidth(
                140f, false, 40f, 840f), 0.001f);
        assertEquals(840f, PixelClockContextualLayoutPolicy.visibleContentWidth(
                900f, true, 40f, 840f), 0.001f);
    }

    @Test
    public void contextualRowStartsBelowVisibleWeather() {
        assertEquals(176f, PixelClockContextualLayoutPolicy.contextualTop(
                100f, 32, true, 138f, 32, 6f), 0.001f);
    }

    @Test
    public void contextualRowStartsBelowDateWhenWeatherHidden() {
        assertEquals(138f, PixelClockContextualLayoutPolicy.contextualTop(
                100f, 32, false, 0f, 0, 6f), 0.001f);
    }

    @Test
    public void hiddenContextualCardNeverMovesExistingContentAnchor() {
        assertEquals(300f, PixelClockContextualLayoutPolicy.lowerContentTop(
                300f, false, 220f, 80, 56f, 12f), 0.001f);
    }

    @Test
    public void visibleContextualCardKeepsExistingAnchorWhenItFitsAboveIt() {
        assertEquals(300f, PixelClockContextualLayoutPolicy.lowerContentTop(
                300f, true, 220f, 40, 40f, 12f), 0.001f);
    }

    @Test
    public void visibleContextualCardPushesContentOnlyWhenClearanceRequiresIt() {
        assertEquals(336f, PixelClockContextualLayoutPolicy.lowerContentTop(
                300f, true, 240f, 84, 56f, 12f), 0.001f);
    }

    @Test
    public void compactContentReclaimsHiddenContextualSlot() {
        assertEquals(232f, PixelClockContextualLayoutPolicy.compactContentTopWithoutContextual(
                300f, 220f, 12f), 0.001f);
        assertEquals(200f, PixelClockContextualLayoutPolicy.compactContentTopWithoutContextual(
                200f, 220f, 12f), 0.001f);
    }

    @Test
    public void smallAodReservesWeatherSlotAcrossAsyncWeatherArrival() {
        assertTrue(PixelClockContextualLayoutPolicy.reserveSmallAodWeatherSlot(true, true));
        assertFalse(PixelClockContextualLayoutPolicy.reserveSmallAodWeatherSlot(false, true));
        assertFalse(PixelClockContextualLayoutPolicy.reserveSmallAodWeatherSlot(true, false));
    }

    @Test
    public void smallAodEntryDefersVisibleContextualPixelsUntilEndpoint() {
        assertTrue(PixelClockContextualLayoutPolicy.deferSmallAodContextualReveal(
                true, true, true, true));
        assertFalse(PixelClockContextualLayoutPolicy.deferSmallAodContextualReveal(
                false, true, true, true));
        assertFalse(PixelClockContextualLayoutPolicy.deferSmallAodContextualReveal(
                true, false, true, true));
        assertFalse(PixelClockContextualLayoutPolicy.deferSmallAodContextualReveal(
                true, true, false, true));
        assertFalse(PixelClockContextualLayoutPolicy.deferSmallAodContextualReveal(
                true, true, true, false));
    }

    @Test
    public void contextualTopClearsTallerCompactClockBottom() {
        assertEquals(212f, PixelClockContextualLayoutPolicy.contextualTopBelowClockAndInfo(
                200f, 12f, 149f, 22, true, 172f, 22, 12f), 0.01f);
        assertEquals(220f, PixelClockContextualLayoutPolicy.contextualTopBelowClockAndInfo(
                180f, 12f, 150f, 30, true, 184f, 24, 12f), 0.01f);
    }
}
