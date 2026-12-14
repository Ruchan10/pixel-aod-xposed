package dev.codex.pixelaod;

import java.util.Locale;

/**
 * Guards stock AOD view suppression so shade/lockscreen window roots (such as
 * NotificationShadeWindowView under ColorOS 17 Panoramic/Seamless AOD), OPlus AOD lifecycle
 * container roots ({@code AodRootLayout}, {@code BaseRootLayout}, {@code AodClockLayout} whose
 * {@code setVisibility(0)} owns {@code AODDisplayUtil.requestScreenState(3)}), shared
 * SystemUIPlugin media/lyric components, and external non-stock views are never hidden.
 */
final class StockAodSuppressionScopePolicy {
    private static final String SHARED_TEMPLATE_COMPONENT_PREFIX =
            "com.oplus.systemui.plugins.shared.template.component.";

    private StockAodSuppressionScopePolicy() {
    }

    static boolean isStockAodSuppressionRootClassName(String className) {
        if (className == null || className.isEmpty()) {
            return false;
        }
        String lower = className.toLowerCase(Locale.US);
        return !lower.contains("notificationshadewindowview");
    }

    /**
     * Returns {@code true} for OPlus AOD container roots whose own {@code visibility} or
     * {@code draw} dispatches vendor panel-doze ownership or hosts our standalone Pixel AOD child.
     * Stock clock suppression must descend into their children rather than forcing {@code GONE}
     * or skipping {@code View.draw} on these containers themselves.
     */
    static boolean isProtectedAodLifecycleContainerClassName(String className) {
        if (className == null || className.isEmpty()) {
            return false;
        }
        String lower = className.toLowerCase(Locale.US);
        return lower.equals("com.oplus.systemui.aod.aodclock.off.aodclocklayout")
                || lower.equals("com.oplus.systemui.aod.aodclock.off.aodrootlayout")
                || lower.equals("com.oplus.systemui.aod.aodclock.off.baserootlayout")
                || lower.equals("com.oplus.aodimpl.aodrootlayout");
    }

    static boolean isProtectedSharedPluginOrLyricMarker(String marker) {
        if (marker == null || marker.isEmpty()) {
            return false;
        }
        String lower = marker.toLowerCase(Locale.US);
        return lower.contains(SHARED_TEMPLATE_COMPONENT_PREFIX)
                || lower.contains("lyric");
    }

    /**
     * Protects custom View classes injected by external overlays or modules outside Android,
     * Google, OPlus/ColorOS/OnePlus, and this module's own namespace from generic substring
     * stock-clock suppression.
     */
    static boolean isExternalNonStockViewClassName(String className) {
        if (className == null || className.isEmpty()) {
            return false;
        }
        String lower = className.toLowerCase(Locale.US);
        if (lower.startsWith("dev.codex.pixelaod.")) {
            return false;
        }
        return !(lower.startsWith("android.")
                || lower.startsWith("androidx.")
                || lower.startsWith("com.android.")
                || lower.startsWith("com.google.android.")
                || lower.startsWith("com.oplus.")
                || lower.startsWith("com.coloros.")
                || lower.startsWith("com.heytap.")
                || lower.startsWith("com.oppo.")
                || lower.startsWith("com.oneplus.")
                || lower.startsWith("oplus.")
                || lower.startsWith("coloros.")
                || lower.startsWith("java.")
                || lower.startsWith("dalvik."));
    }
}
