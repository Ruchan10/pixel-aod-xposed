package dev.codex.pixelaod;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;

import java.util.List;

/**
 * Facade for the module's primary Pixel clock owners ({@link PixelClockPluginHostController} for
 * seamless ClockPlugin surfaces and {@link PixelStandaloneAodHostController} for classic opaque
 * {@code AodRootLayout} surfaces such as OnePlus Nord CE 5 on OOS 16).
 */
final class ActiveClockRendererController {
    private ActiveClockRendererController() {
    }

    static void install(Context context, ClassLoader classLoader) {
        PixelClockPluginHostController.install(context, classLoader);
        PixelStandaloneAodHostController.install(context, classLoader);
    }

    static boolean blocksLegacyPrimaryOwner() {
        return true;
    }

    static boolean hasValidatedHost() {
        return PixelClockPluginHostController.hasValidatedHost()
                || PixelStandaloneAodHostController.hasValidatedHost();
    }

    static void noteLockscreenToAodHandoff(String source) {
        // Legacy-only handoff hook retained as a no-op until S2 removes the old caller surface.
    }

    static void refreshAll(String source) {
        PixelClockPluginHostController.refreshAll(source);
        PixelStandaloneAodHostController.refreshAll(source);
    }

    static void onPixelPeekOverlayChanged(String source) {
        PixelClockPluginHostController.onPixelPeekOverlayChanged(source);
        PixelStandaloneAodHostController.onPixelPeekOverlayChanged(source);
    }

    static void ensureAmbientClockVisibleForPeek(String source) {
        PixelClockPluginHostController.ensureAmbientClockVisibleForPeek(source);
        PixelStandaloneAodHostController.ensureAmbientClockVisibleForPeek(source);
    }

    static int peekForegroundBottomInWindow() {
        int pluginBottom = PixelClockPluginHostController.peekForegroundBottomInWindow();
        if (pluginBottom > 0) {
            return pluginBottom;
        }
        return PixelStandaloneAodHostController.peekForegroundBottomInWindow();
    }

    static int desiredLockscreenNotificationTopInWindowPx() {
        return PixelClockPluginHostController.desiredLockscreenNotificationTopInWindowPx();
    }

    static boolean drawAodIntoNativePeekSurface(
            Canvas canvas, View nativeSurface, String source) {
        if (PixelClockPluginHostController.drawAodIntoNativePeekSurface(
                canvas, nativeSurface, source)) {
            return true;
        }
        return PixelStandaloneAodHostController.drawAodIntoNativePeekSurface(
                canvas, nativeSurface, source);
    }

    static void setPocketGuard(boolean blocked, String source) {
        PixelClockPluginHostController.setPocketGuard(blocked, source);
        PixelStandaloneAodHostController.setPocketGuard(blocked, source);
    }

    static void prepareAodToLockscreenTransition(String source) {
        PixelClockPluginHostController.prepareAodToLockscreenTransition(source);
    }

    static void repairFinishedAodToLockscreen(String source) {
        PixelClockPluginHostController.repairFinishedAodToLockscreen(source);
    }

    static void prepareNonLockscreenAodEntry(String source) {
        PixelClockPluginHostController.prepareNonLockscreenAodEntry(source);
    }

    static void prepareNonLockscreenAodEntryEarly(String source) {
        PixelClockPluginHostController.prepareNonLockscreenAodEntryEarly(source);
    }

    static void prepareLockscreenEntry(String source) {
        PixelClockPluginHostController.prepareLockscreenEntry(source);
    }

    static void prepareNativeLockscreenReturn(String source) {
        PixelClockPluginHostController.prepareNativeLockscreenReturn(source);
    }

    static void suppressForDirectGone(String source) {
        PixelClockPluginHostController.suppressForDirectGone(source);
        PixelStandaloneAodHostController.suppressForDirectGone(source);
    }

    static void teardownStandaloneAod(String source) {
        PixelStandaloneAodHostController.teardownAll(source);
    }

    static void suppressForNativeScene(String source) {
        PixelClockPluginHostController.suppressForNativeScene(source);
    }

    static void resyncForNativeScene(String source) {
        PixelClockPluginHostController.resyncForNativeScene(source);
    }

    static void refreshSemanticData(String source) {
        PixelClockPluginHostController.refreshSemanticData(source);
        PixelStandaloneAodHostController.refreshAll(source + "#semantic");
    }

    static void setAodContent(PixelClockPresentationModel.AodContent content, boolean animate,
            String source) {
        PixelClockPluginHostController.setAodContent(content, animate, source);
        PixelStandaloneAodHostController.setAodContent(content, animate, source);
    }

    static void setLiveAodContent(PixelClockPresentationModel.AodContent content, boolean animate,
            String source) {
        PixelClockPluginHostController.setLiveAodContent(content, animate, source);
        PixelStandaloneAodHostController.setLiveAodContent(content, animate, source);
    }

    static void setInformation(CharSequence date, CharSequence week, CharSequence weather,
            Drawable weatherIcon, String source) {
        PixelClockPluginHostController.setInformation(date, week, weather, weatherIcon, source);
        PixelStandaloneAodHostController.setInformation(date, week, weather, weatherIcon, source);
    }

    static void refreshInformationFromExistingAdapters(String source) {
        PixelClockPluginHostController.refreshInformationFromExistingAdapters(source);
        PixelStandaloneAodHostController.refreshInformationFromExistingAdapters(source);
    }

    static void setNotificationIcons(List<? extends Drawable> icons, String source) {
        PixelClockPluginHostController.setNotificationIcons(icons, source);
        PixelStandaloneAodHostController.setNotificationIcons(icons, source);
    }

    static void setMediaData(CharSequence title, CharSequence artist, Drawable appIcon,
            String source) {
        PixelClockPluginHostController.setMediaData(title, artist, appIcon, source);
        PixelStandaloneAodHostController.setMediaData(title, artist, appIcon, source);
    }

    static void setBurnInTranslation(float x, float y, long durationMillis, String source) {
        PixelClockPluginHostController.setBurnInTranslation(x, y, durationMillis, source);
    }

    static void onTimeTick(String source) {
        PixelClockPluginHostController.onTimeTick(source);
        PixelStandaloneAodHostController.onTimeTick(source);
    }
}
