package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelUdfpsPressedVisualPolicyTest {
    @Test
    public void primaryDrawableIsPressedOnlyForLiveTouchWithHdrEnabled() {
        assertTrue(PixelUdfpsPressedVisualPolicy.primaryDrawablePressed(true, true));
        assertFalse(PixelUdfpsPressedVisualPolicy.primaryDrawablePressed(true, false));
        assertFalse(PixelUdfpsPressedVisualPolicy.primaryDrawablePressed(false, true));
        assertFalse(PixelUdfpsPressedVisualPolicy.primaryDrawablePressed(false, false));
    }

    @Test
    public void replacementIlluminationIsOpaqueOnlyDuringLiveHdrTouch() {
        assertEquals(255,
                PixelUdfpsPressedVisualPolicy.illuminationAlpha(true, true));
        assertEquals(0,
                PixelUdfpsPressedVisualPolicy.illuminationAlpha(false, true));
        assertEquals(0,
                PixelUdfpsPressedVisualPolicy.illuminationAlpha(true, false));
        assertEquals(0,
                PixelUdfpsPressedVisualPolicy.illuminationAlpha(false, false));
    }

    @Test
    public void idleKeepsVendorCarrierOwnershipButRemovesOurIllumination() {
        PixelUdfpsPressedVisualPolicy.VisualState state =
                PixelUdfpsPressedVisualPolicy.resolve(false, true, true);

        assertFalse(state.primaryDrawablePressed());
        assertEquals(0, state.moduleIlluminationAlpha());
        assertTrue(state.preserveVendorCarrierVisibility());
    }

    @Test
    public void liveHdrTouchKeepsVendorCarrierAndLightsOurIllumination() {
        PixelUdfpsPressedVisualPolicy.VisualState state =
                PixelUdfpsPressedVisualPolicy.resolve(true, true, true);

        assertTrue(state.primaryDrawablePressed());
        assertEquals(255, state.moduleIlluminationAlpha());
        assertTrue(state.preserveVendorCarrierVisibility());
    }

    @Test
    public void stablePressedCarrierIsInvisibleWhenIdleAndRestoresOriginalAlphaOnTouch() {
        assertEquals(0f,
                PixelUdfpsPressedVisualPolicy.pressedCarrierViewAlpha(false, 0.73f), 0f);
        assertEquals(0.73f,
                PixelUdfpsPressedVisualPolicy.pressedCarrierViewAlpha(true, 0.73f), 0f);
        assertEquals(1f,
                PixelUdfpsPressedVisualPolicy.pressedCarrierViewAlpha(true, 2f), 0f);
    }

    @Test
    public void hdrWindowUsesSdrHeadroomUntilThereIsARealHdrTouch() {
        assertEquals(1f,
                PixelUdfpsPressedVisualPolicy.desiredHdrHeadroom(false, true, 5f), 0f);
        assertEquals(5f,
                PixelUdfpsPressedVisualPolicy.desiredHdrHeadroom(true, true, 5f), 0f);
        assertEquals(1f,
                PixelUdfpsPressedVisualPolicy.desiredHdrHeadroom(true, false, 5f), 0f);
    }
    @Test
    public void hdrDisabledKeepsVendorOpticalCarrierAndPressedAnimationNative() {
        assertFalse(PixelUdfpsPressedVisualPolicy.useModulePressedCarrier(false));
        assertFalse(PixelUdfpsPressedVisualPolicy.suppressVendorPressedAnimation(false));
        assertEquals(0,
                PixelUdfpsPressedVisualPolicy.illuminationAlpha(true, false));
    }

    @Test
    public void hdrEnabledAllowsModulePressedCarrierOwnership() {
        assertTrue(PixelUdfpsPressedVisualPolicy.useModulePressedCarrier(true));
        assertTrue(PixelUdfpsPressedVisualPolicy.suppressVendorPressedAnimation(true));
    }
}
