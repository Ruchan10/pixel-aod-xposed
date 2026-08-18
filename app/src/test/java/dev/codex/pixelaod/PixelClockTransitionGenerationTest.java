package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockTransitionGenerationTest {
    @Test
    public void staleLiveAodGenerationCannotWinAfterRetarget() {
        PixelClockTransitionGeneration generations = new PixelClockTransitionGeneration();

        long first = generations.begin();
        long second = generations.begin();

        assertFalse(generations.isCurrent(first));
        assertTrue(generations.isCurrent(second));
    }

    @Test
    public void invalidationCancelsPendingGeneration() {
        PixelClockTransitionGeneration generations = new PixelClockTransitionGeneration();

        long pending = generations.begin();
        generations.invalidate();

        assertFalse(generations.isCurrent(pending));
    }
}
