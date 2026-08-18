package dev.codex.pixelaod;

import android.content.Context;
import android.graphics.drawable.Drawable;

import java.util.List;

/**
 * Startup-selected facade for the module's one primary clock owner.
 *
 * <p>The startup installer is intentionally the only place that names both concrete controller
 * implementations. Runtime callers use this facade so a PRIMARY process cannot accidentally
 * call the legacy controller or create a legacy primary view.</p>
 */
final class ActiveClockRendererController {
    private static final ClockRendererStartupRouter.Installer PRODUCTION_INSTALLER =
            new ClockRendererStartupRouter.Installer() {
                @Override
                public void installLegacy(Context context, ClassLoader classLoader) {
                    ClockPluginHostController.install(context, classLoader);
                }

                @Override
                public void installPixel(Context context, ClassLoader classLoader) {
                    PixelClockPluginHostController.install(context, classLoader);
                }
            };

    private ActiveClockRendererController() {
    }

    static ClockRendererStartupRouter.Installer productionInstaller() {
        return PRODUCTION_INSTALLER;
    }

    static boolean isPixelPort() {
        return PixelAodFeatureFlags.usePixelClockRenderer();
    }

    static boolean blocksLegacyPrimaryOwner() {
        return isPixelPort();
    }

    static boolean hasValidatedHost() {
        return isPixelPort()
                ? PixelClockPluginHostController.hasValidatedHost()
                : ClockPluginHostController.hasValidatedHost();
    }

    static void noteLockscreenToAodHandoff(String source) {
        if (!isPixelPort()) {
            ClockPluginHostController.noteLockscreenToAodHandoff(source);
        }
    }

    static void refreshAll(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.refreshAll(source);
        } else {
            ClockPluginHostController.refreshAll(source);
        }
    }

    static void prepareAodToLockscreenTransition(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.prepareAodToLockscreenTransition(source);
        }
    }

    static void prepareNonLockscreenAodEntry(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.prepareNonLockscreenAodEntry(source);
        } else {
            ClockPluginHostController.prepareNonLockscreenAodEntry(source);
        }
    }

    static void prepareNonLockscreenAodEntryEarly(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.prepareNonLockscreenAodEntryEarly(source);
        }
    }

    static void prepareLockscreenEntry(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.prepareLockscreenEntry(source);
        } else {
            ClockPluginHostController.refreshAll(source + "#legacy-lockscreen");
        }
    }

    static void refreshSemanticData(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.refreshSemanticData(source);
        }
    }

    static void setAodContent(PixelClockPresentationModel.AodContent content, boolean animate,
            String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.setAodContent(content, animate, source);
        }
        // Legacy content remains owned by the existing semantic/visual path until Slice 3.
    }

    static void setLiveAodContent(PixelClockPresentationModel.AodContent content, boolean animate,
            String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.setLiveAodContent(content, animate, source);
        }
    }

    static void setInformation(CharSequence date, CharSequence week, CharSequence weather,
            Drawable weatherIcon, String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.setInformation(date, week, weather, weatherIcon, source);
        }
    }

    static void refreshInformationFromExistingAdapters(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.refreshInformationFromExistingAdapters(source);
        }
    }

    static void setNotificationIcons(List<? extends Drawable> icons, String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.setNotificationIcons(icons, source);
        }
    }

    static void setMediaData(CharSequence title, CharSequence artist, Drawable appIcon,
            String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.setMediaData(title, artist, appIcon, source);
        }
    }

    static void setBurnInTranslation(float x, float y, long durationMillis, String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.setBurnInTranslation(x, y, durationMillis, source);
        }
    }

    static void onTimeTick(String source) {
        if (isPixelPort()) {
            PixelClockPluginHostController.onTimeTick(source);
        }
    }
}
