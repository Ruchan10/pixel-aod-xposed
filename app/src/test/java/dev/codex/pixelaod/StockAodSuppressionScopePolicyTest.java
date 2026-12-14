package dev.codex.pixelaod;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StockAodSuppressionScopePolicyTest {
    @Test
    public void shadeWindowIsRejectedAsStockAodSuppressionRoot() {
        assertFalse(StockAodSuppressionScopePolicy.isStockAodSuppressionRootClassName(
                "com.android.systemui.shade.NotificationShadeWindowView"));
        assertFalse(StockAodSuppressionScopePolicy.isStockAodSuppressionRootClassName(null));
        assertFalse(StockAodSuppressionScopePolicy.isStockAodSuppressionRootClassName(""));
    }

    @Test
    public void aodRootAndClockLayoutAreAcceptedAsStockAodSuppressionRoots() {
        assertTrue(StockAodSuppressionScopePolicy.isStockAodSuppressionRootClassName(
                "com.oplus.systemui.aod.aodclock.off.AodRootLayout"));
        assertTrue(StockAodSuppressionScopePolicy.isStockAodSuppressionRootClassName(
                "com.oplus.systemui.aod.aodclock.off.AodClockLayout"));
    }

    @Test
    public void sharedMediaTemplateAndLyricMarkersAreProtected() {
        assertTrue(StockAodSuppressionScopePolicy.isProtectedSharedPluginOrLyricMarker(
                "com.oplus.systemui.plugins.shared.template.component.media.view.OplusLottieAnimationView id=com.oplus.systemui.plugins:id/lottie_btn"));
        assertTrue(StockAodSuppressionScopePolicy.isProtectedSharedPluginOrLyricMarker(
                "com.oplus.systemui.media.LockscreenLyricView id=com.android.systemui:id/lyric_container"));
        assertFalse(StockAodSuppressionScopePolicy.isProtectedSharedPluginOrLyricMarker(
                "com.oplus.systemui.aod.aodclock.off.media.AodMediaLayout id=com.android.systemui:id/aod_media_container"));
        assertFalse(StockAodSuppressionScopePolicy.isProtectedSharedPluginOrLyricMarker(null));
    }

    @Test
    public void oplusAodLifecycleContainersAreProtectedFromDirectHideOrDrawShortCircuit() {
        assertTrue(StockAodSuppressionScopePolicy.isProtectedAodLifecycleContainerClassName(
                "com.oplus.systemui.aod.aodclock.off.AodClockLayout"));
        assertTrue(StockAodSuppressionScopePolicy.isProtectedAodLifecycleContainerClassName(
                "com.oplus.systemui.aod.aodclock.off.AodRootLayout"));
        assertTrue(StockAodSuppressionScopePolicy.isProtectedAodLifecycleContainerClassName(
                "com.oplus.systemui.aod.aodclock.off.BaseRootLayout"));
        assertTrue(StockAodSuppressionScopePolicy.isProtectedAodLifecycleContainerClassName(
                "com.oplus.systemui.aod.aodclock.off.AodRootLayout".replace("systemui.aod.aodclock.off", "aodimpl")));
        assertFalse(StockAodSuppressionScopePolicy.isProtectedAodLifecycleContainerClassName(
                "com.oplus.systemui.aod.aodclock.off.clock.ClockLayout"));
        assertFalse(StockAodSuppressionScopePolicy.isProtectedAodLifecycleContainerClassName(null));
    }

    @Test
    public void externalNonStockOverlayViewsAreProtectedFromStockSuppression() {
        assertTrue(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(
                "org.example.overlay.CustomShadeContainerView"));
        assertTrue(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(
                "io.custom.ui.AmbientPanelView"));
        assertFalse(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(
                "com.oplus.systemui.aod.aodclock.off.clock.ClockLayout"));
        assertFalse(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(
                "com.android.systemui.statusbar.notification.stack.NotificationStackScrollLayout"));
        assertFalse(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(
                "android.widget.FrameLayout"));
        assertFalse(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(
                "dev.codex.pixelaod.PixelClockHostView"));
        assertFalse(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(null));
        assertFalse(StockAodSuppressionScopePolicy.isExternalNonStockViewClassName(""));
    }
}