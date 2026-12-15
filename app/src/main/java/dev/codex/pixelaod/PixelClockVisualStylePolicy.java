package dev.codex.pixelaod;

/** Pure clock color and information-shadow contract owned by the Pixel host. */
final class PixelClockVisualStylePolicy {
    static final int LOCKSCREEN_FALLBACK_CLOCK_COLOR = 0xffcde5ff;
    static final int INFORMATION_SHADOW_COLOR = 1711276032;
    static final float INFORMATION_SHADOW_RADIUS_DP = 1.5f;
    static final float INFORMATION_SHADOW_DY_DP = 0.5f;

    private PixelClockVisualStylePolicy() {
    }

    static int clockColor(PixelClockPresentationModel.Scene scene, boolean dozing,
            int monetColor, int aodMonetColor) {
        if (dozing) {
            if (aodMonetColor != Integer.MIN_VALUE) {
                return aodMonetColor;
            }
            if (monetColor != Integer.MIN_VALUE) {
                return monetColor;
            }
            return LOCKSCREEN_FALLBACK_CLOCK_COLOR;
        }
        if (scene == PixelClockPresentationModel.Scene.IMMERSED) {
            return 0xffffffff;
        }
        return monetColor == Integer.MIN_VALUE
                ? LOCKSCREEN_FALLBACK_CLOCK_COLOR : monetColor;
    }

    /** Overflow text is part of the notification glyph row and must use its resolved accent. */
    static int notificationOverflowColor(int notificationIconColor) {
        return notificationIconColor;
    }

    /** Android 17 secondary AOD At a Glance rows render in crisp white while clock stays Tone 90. */
    static int contextualAccentColor(PixelClockPresentationModel.Scene scene, boolean dozing,
            int monetColor, int aodMonetColor) {
        return contextualAccentColor(scene, dozing, monetColor, aodMonetColor, false);
    }

    /** Classic mode tints AOD contextual rows with Monet; Android 17 keeps crisp white. */
    static int contextualAccentColor(PixelClockPresentationModel.Scene scene, boolean dozing,
            int monetColor, int aodMonetColor, boolean classic) {
        if (classic) {
            return clockColor(scene, dozing, monetColor, aodMonetColor);
        }
        if (dozing) {
            return 0xffffffff;
        }
        return clockColor(scene, false, monetColor, aodMonetColor);
    }

    /** Pixel contextual content is full-strength; row alpha owns enter/leave animation. */
    static float contextualContentAlpha(boolean visible) {
        return visible ? 1f : 0f;
    }

    static boolean shouldApplyInformationShadow(PixelClockPresentationModel.Scene visualScene,
            boolean dozing, boolean partialAod, boolean mediaContent) {
        return shouldApplyInformationShadow(visualScene, dozing, partialAod, mediaContent, false);
    }

    static boolean shouldApplyInformationShadow(PixelClockPresentationModel.Scene visualScene,
            boolean dozing, boolean partialAod, boolean mediaContent, boolean classic) {
        if (!classic) {
            return !dozing && visualScene != PixelClockPresentationModel.Scene.IMMERSED;
        }
        return visualScene != PixelClockPresentationModel.Scene.IMMERSED
                && !(dozing && partialAod && mediaContent);
    }
}
