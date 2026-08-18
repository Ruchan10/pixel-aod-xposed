package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class PixelClockColonAnimationPolicyTest {
    @Test
    public void appearingColonUsesReferenceDelayAndAlphaDuration() {
        assertEquals(286L, PixelClockColonAnimationPolicy.alphaStartDelay(1f, 0f, 550L));
        assertEquals(121L, PixelClockColonAnimationPolicy.alphaDuration(550L));
    }

    @Test
    public void disappearingColonStartsImmediatelyAndNeverUsesZeroDuration() {
        assertEquals(0L, PixelClockColonAnimationPolicy.alphaStartDelay(0f, 1f, 550L));
        assertEquals(1L, PixelClockColonAnimationPolicy.alphaDuration(0L));
    }
}
