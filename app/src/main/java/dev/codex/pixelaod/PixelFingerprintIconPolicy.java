package dev.codex.pixelaod;

final class PixelFingerprintIconPolicy {
    private static final String[] BUILTIN_DRAWABLE_PREFIXES = {
            "android.",
            "androidx.",
            "com.android.",
            "com.oplus.",
            "com.coloros.",
            "dev.codex.pixelaod."
    };

    private PixelFingerprintIconPolicy() {
    }

    enum DispatchTarget {
        VIEW_HANDLER,
        MAIN_DISCOVERY
    }

    static DispatchTarget dispatchTarget(boolean hasViewAnchor) {
        return hasViewAnchor ? DispatchTarget.VIEW_HANDLER : DispatchTarget.MAIN_DISCOVERY;
    }

    static int opaqueColor(int color) {
        return (color & 0x00ffffff) | 0xff000000;
    }

    static boolean useAodStyle(boolean onDozeState, boolean onDreamingStart,
            boolean screenTurnedOff) {
        return onDozeState || onDreamingStart || screenTurnedOff;
    }

    static boolean useAodStyle(boolean interactive, boolean onDozeState,
            boolean onDreamingStart, boolean screenTurnedOff) {
        return !interactive || useAodStyle(onDozeState, onDreamingStart, screenTurnedOff);
    }

    static float lockscreenLayerAlpha(float aodProgress) {
        return 1f - Math.max(0f, Math.min(1f, aodProgress));
    }

    static float lockscreenBackgroundAlpha(boolean primaryCarrier, float aodProgress) {
        return primaryCarrier ? lockscreenLayerAlpha(aodProgress) : 0f;
    }

    static boolean shouldReplaceCarrier(boolean primaryCarrier) {
        return primaryCarrier;
    }

    static boolean shouldShowNativePressedLayer(boolean fingerDown) {
        return fingerDown;
    }

    static boolean isCompetingDrawableClass(String className) {
        if (className == null || className.isEmpty()) {
            return false;
        }
        for (String prefix : BUILTIN_DRAWABLE_PREFIXES) {
            if (className.startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    static boolean shouldUsePixelIcon(boolean enabled, String currentDrawableClass) {
        return enabled;
    }

    enum RefreshMode {
        SKIP,
        STYLE_EXISTING_NATIVE,
        REFRESH_CARRIER
    }

    static RefreshMode refreshMode(boolean interactive, boolean modulePolicyAllowsDisplay,
            boolean powerPolicyDenied, boolean nativeCarrierVisible) {
        return refreshMode(interactive, modulePolicyAllowsDisplay, powerPolicyDenied,
                nativeCarrierVisible, false);
    }

    static RefreshMode refreshMode(boolean interactive, boolean modulePolicyAllowsDisplay,
            boolean powerPolicyDenied, boolean nativeCarrierVisible,
            boolean nativeTimeoutFodHidden) {
        if (interactive) {
            return RefreshMode.REFRESH_CARRIER;
        }
        // A native FOD timeout is fingerprint-specific. Continuous Pixel AOD may stay alive,
        // but it must not use that broader display policy to reclaim the hidden FOD carrier.
        if (nativeTimeoutFodHidden) {
            return RefreshMode.SKIP;
        }
        if (modulePolicyAllowsDisplay || !powerPolicyDenied) {
            return RefreshMode.REFRESH_CARRIER;
        }
        return nativeCarrierVisible ? RefreshMode.STYLE_EXISTING_NATIVE : RefreshMode.SKIP;
    }

    static boolean shouldRefreshAfterAodPolicy(boolean interactive,
            boolean modulePolicyAllowsDisplay, boolean powerPolicyDenied) {
        // While the screen is non-interactive, a power-policy denial hands steady carrier
        // visibility back to the vendor hide lifecycle. Do not reapply our carrier from a
        // delayed FOD callback, but keep interactive and normally allowed AOD refreshes.
        return refreshMode(interactive, modulePolicyAllowsDisplay, powerPolicyDenied, false)
                == RefreshMode.REFRESH_CARRIER;
    }
}
