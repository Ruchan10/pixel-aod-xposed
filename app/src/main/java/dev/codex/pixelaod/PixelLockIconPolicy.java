package dev.codex.pixelaod;

// Pure policy mapping ColorOS lock/face-auth states and wallpaper tone to authentic
// AOSP/Pixel FaceUnlockImageView and Material lock icons extracted from SystemUIGoogle.
final class PixelLockIconPolicy {
    // Observed from OplusLockIconViewControllerExImpl#getState() on ColorOS 15/16.
    static final int OPLUS_STATE_LOCKED = 0;
    static final int OPLUS_STATE_UNLOCKED = 1;
    static final int OPLUS_STATE_SCANNING = 2;
    static final int OPLUS_STATE_FAILED = 4;

    // Matches SystemUIGoogle 24dp Material vector size (face_scanning / face_success /
    // face_not_verified / ic_lock_locked) and yields equal 63-65px gaps on OnePlus 12.
    static final float ICON_GLYPH_SIZE_DP = 24f;
    static final float VECTOR_VIEWPORT_SIZE = 24f;

    // Exact animation specs from SystemUIGoogle FaceUnlockImageView.
    static final long SCANNING_PULSE_DURATION_MS = 1000L;
    static final float SCANNING_PULSE_PEAK_SCALE = 1.2f;
    static final long SUCCESS_FLIP_DURATION_MS = 800L;
    static final float SUCCESS_FLIP_DEGREES = 360f;
    static final long FAILURE_SHAKE_DURATION_MS = 500L;
    // 10px at 440dpi (2.75 density) in FaceUnlockImageView -> 3.636dp.
    static final float FAILURE_SHAKE_AMPLITUDE_DP = 10f / 2.75f;

    static final int LIGHT_WALLPAPER_ICON_COLOR = 0xDE1C1B1F;
    static final int DARK_WALLPAPER_ICON_COLOR = 0xFFFFFFFF;
    static final int DARK_WALLPAPER_SHADOW_COLOR = 0x66000000;

    // Verbatim pathData from SystemUIGoogle res/drawable/ic_lock_locked.xml (fillType=evenOdd).
    static final String PATH_LOCK_LOCKED =
            "M17,8H18C19.1,8 20,8.9 20,10V20C20,21.1 19.1,22 18,22H6C4.9,22 4,21.1 4,20V10C4,8.9 4.9,8 6,8H7V6C7,3.24 9.24,1 12,1C14.76,1 17,3.24 17,6V8ZM12,3C10.34,3 9,4.34 9,6V8H15V6C15,4.34 13.66,3 12,3ZM6,20V10H18V20H6ZM14,15C14,16.1 13.1,17 12,17C10.9,17 10,16.1 10,15C10,13.9 10.9,13 12,13C13.1,13 14,13.9 14,15Z";

    // Verbatim pathData from SystemUIGoogle res/drawable/face_scanning.xml (Material ic_face).
    static final String PATH_FACE_SCANNING =
            "M10.25,13c0,0.69 -0.56,1.25 -1.25,1.25S7.75,13.69 7.75,13s0.56,-1.25 1.25,-1.25 1.25,0.56 1.25,1.25zM15,11.75c-0.69,0 -1.25,0.56 -1.25,1.25s0.56,1.25 1.25,1.25 1.25,-0.56 1.25,-1.25 -0.56,-1.25 -1.25,-1.25zM22,12c0,5.52 -4.48,10 -10,10S2,17.52 2,12 6.48,2 12,2s10,4.48 10,10zM10.66,4.12C12.06,6.44 14.6,8 17.5,8c0.46,0 0.91,-0.05 1.34,-0.12C17.44,5.56 14.9,4 12,4c-0.46,0 -0.91,0.05 -1.34,0.12zM4.42,9.47c1.71,-0.97 3.03,-2.55 3.66,-4.44C6.37,6 5.05,7.58 4.42,9.47zM20,12c0,-0.78 -0.12,-1.53 -0.33,-2.24 -0.7,0.15 -1.42,0.24 -2.17,0.24 -3.13,0 -5.92,-1.44 -7.76,-3.69C8.69,8.87 6.6,10.88 4,11.86c0.01,0.04 0,0.09 0,0.14 0,4.41 3.59,8 8,8s8,-3.59 8,-8z";

    // Verbatim pathData from SystemUIGoogle res/drawable/face_success.xml.
    static final String PATH_FACE_SUCCESS =
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8zM16.59,7.58L10,14.17l-2.59,-2.58L6,13l4,4 8,-8z";

    // Verbatim pathData from SystemUIGoogle res/drawable/face_not_verified.xml (3 paths).
    static final String PATH_FACE_NOT_VERIFIED_RIGHT_EYE =
            "M15.5,9.5m-1.5,0a1.5,1.5 0,1 1,3 0a1.5,1.5 0,1 1,-3 0";
    static final String PATH_FACE_NOT_VERIFIED_LEFT_EYE =
            "M8.5,9.5m-1.5,0a1.5,1.5 0,1 1,3 0a1.5,1.5 0,1 1,-3 0";
    static final String PATH_FACE_NOT_VERIFIED_BODY =
            "M12,14c-2.33,0 -4.32,1.45 -5.12,3.5h1.67c0.69,-1.19 1.97,-2 3.45,-2s2.75,0.81 3.45,2h1.67c-0.8,-2.05 -2.79,-3.5 -5.12,-3.5zM11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8z";

    enum IconState {
        LOCKED,
        SCANNING,
        UNLOCKED,
        FAILED
    }

    static final class VectorSpec {
        final String[] pathData;
        final boolean evenOddFill;

        VectorSpec(boolean evenOddFill, String... pathData) {
            this.evenOddFill = evenOddFill;
            this.pathData = pathData;
        }
    }

    private static final VectorSpec SPEC_LOCKED = new VectorSpec(true, PATH_LOCK_LOCKED);
    private static final VectorSpec SPEC_SCANNING = new VectorSpec(false, PATH_FACE_SCANNING);
    private static final VectorSpec SPEC_UNLOCKED = new VectorSpec(false, PATH_FACE_SUCCESS);
    private static final VectorSpec SPEC_FAILED = new VectorSpec(
            false,
            PATH_FACE_NOT_VERIFIED_RIGHT_EYE,
            PATH_FACE_NOT_VERIFIED_LEFT_EYE,
            PATH_FACE_NOT_VERIFIED_BODY
    );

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

    static VectorSpec resolveVectorSpec(IconState state) {
        if (state == null) {
            return SPEC_LOCKED;
        }
        switch (state) {
            case SCANNING:
                return SPEC_SCANNING;
            case UNLOCKED:
                return SPEC_UNLOCKED;
            case FAILED:
                return SPEC_FAILED;
            case LOCKED:
            default:
                return SPEC_LOCKED;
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
