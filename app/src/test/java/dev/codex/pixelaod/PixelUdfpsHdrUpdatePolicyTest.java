package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelUdfpsHdrUpdatePolicyTest {
    @Test
    public void firstSurfaceUpdateAlwaysApplies() {
        assertTrue(PixelUdfpsHdrUpdatePolicy.shouldApply(
                false, false, false, false, false));
    }

    @Test
    public void identicalStateOnSameSurfaceIsSkipped() {
        assertFalse(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, true, true, true, false));
        assertFalse(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, false, true, false, false));
    }

    @Test
    public void pressTransitionAppliesOnSameSurface() {
        assertTrue(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, false, true, true, false));
        assertTrue(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, true, true, false, false));
    }

    @Test
    public void recreatedSurfaceReappliesEvenWhenPressStateIsUnchanged() {
        assertTrue(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, true, false, true, false));
        assertTrue(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, false, false, false, false));
    }

    @Test
    public void forcedLayoutRefreshReappliesOnSameSurface() {
        assertTrue(PixelUdfpsHdrUpdatePolicy.shouldApply(
                true, true, true, true, true));
    }
}
