package dev.codex.pixelaod;

/** Ownership boundary for the M7 system-icon + custom-success-ripple UDFPS mode. */
final class PixelUdfpsOwnershipPolicy {
    private PixelUdfpsOwnershipPolicy() {
    }

    static boolean ownsReplacementVisuals(boolean pixelRenderer, boolean replacementEnabled) {
        return pixelRenderer && replacementEnabled;
    }

    static boolean ownsSuccessRipple(boolean pixelRenderer, boolean successRippleEnabled) {
        return pixelRenderer && successRippleEnabled;
    }

    static boolean mayMutateVendorVisuals(boolean replacementOwned,
            boolean trackedReplacementState) {
        return replacementOwned || trackedReplacementState;
    }

    static boolean suppressStockRipple(boolean customSuccessOwned, boolean targetAvailable,
            boolean replacementOwned, boolean unlockedRippleMethod) {
        if (!customSuccessOwned || !targetAvailable) {
            return false;
        }
        // Replacement mode keeps the historical Pixel behavior. System-icon mode preserves the
        // native dwell/press feedback and suppresses only the native unlock-success ripple.
        return replacementOwned || unlockedRippleMethod;
    }
}
