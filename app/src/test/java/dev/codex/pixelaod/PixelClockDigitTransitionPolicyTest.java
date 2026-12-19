package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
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
}
