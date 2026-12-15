package dev.codex.pixelaod;

/**
 * Pure policy mapping ColorOS lock/face-auth states and wallpaper tone to an AOSP/Pixel-style
 * top lock icon presentation.
 */
final class PixelLockIconPolicy {
    // Observed from OplusLockIconViewControllerExImpl#getState() on ColorOS 15/16.
    static final int OPLUS_STATE_LOCKED = 0;
    static final int OPLUS_STATE_UNLOCKED = 1;
    static final int OPLUS_STATE_SCANNING = 2;
    static final int OPLUS_STATE_FAILED = 4;

    // 22 dp glyph matches AOSP FaceUnlockImageView/padlock optical weight and preserves equal
    // 1:1 vertical spacing between punch-hole cutout, lock icon, and compact Small Clock.
    static final float ICON_GLYPH_SIZE_DP = 22f;

    static final int LIGHT_WALLPAPER_ICON_COLOR = 0xDE1C1B1F;
    static final int DARK_WALLPAPER_ICON_COLOR = 0xFFFFFFFF;
    static final int DARK_WALLPAPER_SHADOW_COLOR = 0x66000000;

    enum IconState {
        LOCKED,
        SCANNING,
        UNLOCKED,
        FAILED
    }

    private PixelLockIconPolicy() {
    }

    static IconState mapOplusState(int oplusState) {
        switch (oplusState) {
            case OPLUS_STATE_UNLOCKED:
                return IconState.UNLOCKED;
            case OPLUS_STATE_SCANNING:
                return IconState.SCANNING;
            case OPLUS_STATE_FAILED:
                return IconState.FAILED;
            case OPLUS_STATE_LOCKED:
            default:
                return IconState.LOCKED;
        }
    }

    static int resolveIconColor(boolean lightWallpaper) {
        return lightWallpaper ? LIGHT_WALLPAPER_ICON_COLOR : DARK_WALLPAPER_ICON_COLOR;
    }

    static boolean shouldDrawDropShadow(boolean lightWallpaper) {
        return !lightWallpaper;
    }

    static float resolveGlyphSizePx(int displayWidthPx, int fallbackWidthPx) {
        return PixelDesignMetricsPolicy.toPixels(ICON_GLYPH_SIZE_DP, displayWidthPx, fallbackWidthPx);
    }
}
