package dev.codex.pixelaod;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PixelUdfpsOwnershipPolicyTest {
    @Test
    public void systemIconModeDoesNotOwnVendorVisualsButCanOwnSuccessRipple() {
        assertFalse(PixelUdfpsOwnershipPolicy.ownsReplacementVisuals(true, false));
        assertTrue(PixelUdfpsOwnershipPolicy.ownsSuccessRipple(true, true));
        assertFalse(PixelUdfpsOwnershipPolicy.mayMutateVendorVisuals(false, false));
    }

    @Test
    public void trackedReplacementCanBeRestoredOnceAfterToggleOff() {
        assertTrue(PixelUdfpsOwnershipPolicy.mayMutateVendorVisuals(false, true));
    }

    @Test
    public void systemIconModeSuppressesOnlyNativeUnlockRipple() {
        assertTrue(PixelUdfpsOwnershipPolicy.suppressStockRipple(true, true,
                false, true));
        assertFalse(PixelUdfpsOwnershipPolicy.suppressStockRipple(true, true,
                false, false));
    }

    @Test
    public void missingCustomRippleTargetNeverSuppressesNativeRipple() {
        assertFalse(PixelUdfpsOwnershipPolicy.suppressStockRipple(true, false,
                false, true));
        assertFalse(PixelUdfpsOwnershipPolicy.suppressStockRipple(false, true,
                false, true));
    }

    @Test
    public void replacementModeRetainsHistoricalRippleSuppression() {
        assertTrue(PixelUdfpsOwnershipPolicy.suppressStockRipple(true, true,
                true, false));
    }

    @Test
    public void releasePrimaryGlyphOwnershipIsExplicit() {
        assertTrue(PixelAodUdfpsRuntimePolicy.primaryGlyphOwnedBySystem(false));
        assertFalse(PixelAodUdfpsRuntimePolicy.primaryGlyphOwnedBySystem(true));
    }
}
