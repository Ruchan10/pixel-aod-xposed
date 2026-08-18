package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class PixelUdfpsPressedAnimationPolicyTest {
    @Test
    public void replacementHdrPathSuppressesVendorPressedAnimation() {
        assertTrue(PixelUdfpsPressedAnimationPolicy.shouldSuppress(true, true));
        assertEquals(Boolean.FALSE,
                PixelUdfpsPressedAnimationPolicy.overrideHasPressedAnimation(true, true));
        assertEquals(Float.valueOf(1f),
                PixelUdfpsPressedAnimationPolicy.overrideScalePressedAnim(true, true));
    }

    @Test
    public void replacementSuppressesVendorAnimationRegardlessOfHdrMode() {
        assertFalse(PixelUdfpsPressedAnimationPolicy.shouldSuppress(false, true));
        assertTrue(PixelUdfpsPressedAnimationPolicy.shouldSuppress(true, false));
        assertNull(PixelUdfpsPressedAnimationPolicy.overrideHasPressedAnimation(false, true));
        assertEquals(Boolean.FALSE,
                PixelUdfpsPressedAnimationPolicy.overrideHasPressedAnimation(true, false));
        assertEquals(Float.valueOf(1f),
                PixelUdfpsPressedAnimationPolicy.overrideScalePressedAnim(true, false));
    }
}
