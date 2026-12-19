package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class PixelClockDigitTransitionPolicyTest {
    @Test
    public void animatesOnlyOnInteractiveLockscreenWhenMinuteChanges() {
        assertTrue(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, false, false, false, true, "0959", "1000"));
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, false, false, false, true, "1000", "1000"));
    }

    @Test
    public void neverAnimatesOnAodOrDuringConflictingTransitions() {
        // AOD dozing must never animate
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                true, true, false, false, false, true, "0959", "1000"));
        // Surface hidden
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, false, false, false, false, true, "0959", "1000"));
        // Scene transition active
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, true, false, false, true, "0959", "1000"));
        // Fidget or charge animation active
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, false, true, false, true, "0959", "1000"));
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, false, false, true, true, "0959", "1000"));
        // System animations disabled
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, false, false, false, false, "0959", "1000"));
        // Invalid lengths
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitTransition(
                false, true, false, false, false, true, "", "1000"));
    }

    @Test
    public void selectsOnlyChangedDigitIndices() {
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("1234", "1235", 0));
        assertTrue(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("1234", "1235", 3));
        assertTrue(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("0959", "1000", 0));
        assertTrue(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("0959", "1000", 1));
        assertTrue(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("0959", "1000", 2));
        assertTrue(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("0959", "1000", 3));
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("1234", "1235", -1));
        assertFalse(PixelClockDigitTransitionPolicy.shouldAnimateDigitIndex("123", "1235", 0));
    }

    @Test
    public void clampsVerticalRollTravelToReadableRange() {
        assertEquals(36f, PixelClockDigitTransitionPolicy.verticalTravelPx(100f, 36f, 102f), 0.01f);
        assertEquals(44f, PixelClockDigitTransitionPolicy.verticalTravelPx(200f, 36f, 102f), 0.01f);
        assertEquals(102f, PixelClockDigitTransitionPolicy.verticalTravelPx(700f, 36f, 102f), 0.01f);
        assertEquals(36f, PixelClockDigitTransitionPolicy.verticalTravelPx(Float.NaN, 36f, 102f), 0.01f);
    }
}
