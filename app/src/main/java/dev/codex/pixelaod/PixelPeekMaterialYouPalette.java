package dev.codex.pixelaod;

import android.content.Context;
import android.content.res.Configuration;

/** Resolves Android 17 Material You light/dark ambient surfaces for the transient Pixel Peek card. */
final class PixelPeekMaterialYouPalette {
    private static final int FALLBACK_BACKGROUND = 0xff283030;
    private static final int FALLBACK_DARK_ACCENT = 0xff3b4a5a;
    private static final int FALLBACK_DARK_PILL = 0xff465264;
    private static final int FALLBACK_LIGHT_NEUTRAL = 0xfff2f4f7;
    private static final int FALLBACK_LIGHT_ACCENT = 0xff4b6078;
    private static final int FALLBACK_LIGHT_PILL = 0xffdce6f2;
    private static final float PRIMARY_TINT_FRACTION = 0.10f;
    private static final int MAX_CHANNEL = 56;
    private static final float LIGHT_AOD_SURFACE_SCALE = 0.538f;
    private static final int LIGHT_SURFACE_MIN_CHANNEL = 120;
    private static final int LIGHT_SURFACE_MAX_CHANNEL = 138;
    static final int LIGHT_ICON_ON_DARK_BG = 0xffffffff;
    static final int DARK_ICON_ON_LIGHT_BG = 0xff1c1f24;
    static final int TRANSPARENT_ICON_NO_BACKING = 0;
    private static final float VERY_DARK_COLOR_ICON_LUMINANCE_THRESHOLD = 0.08f;
    private static final float DARK_CARD_LUMINANCE_THRESHOLD = 0.10f;
    private static final float LIGHT_ACCENT_LUMINANCE_THRESHOLD = 0.45f;
    private static final float MIN_ICON_CONTRAST_RATIO = 3.0f;
    private static final float MIN_ACCENT_CARD_CONTRAST_RATIO = 1.35f;

    static final class CardColors {
        final int cardBackground;
        final int primaryText;
        final int secondaryText;
        final int pillBackground;
        final int pillIcon;
        final int avatarFallbackBackground;
        final int avatarFallbackIcon;

        CardColors(int cardBackground, int primaryText, int secondaryText,
                int pillBackground, int pillIcon,
                int avatarFallbackBackground, int avatarFallbackIcon) {
            this.cardBackground = cardBackground;
            this.primaryText = primaryText;
            this.secondaryText = secondaryText;
            this.pillBackground = pillBackground;
            this.pillIcon = pillIcon;
            this.avatarFallbackBackground = avatarFallbackBackground;
            this.avatarFallbackIcon = avatarFallbackIcon;
        }
    }

    private PixelPeekMaterialYouPalette() {
    }

    static int background(Context context) {
        if (context == null) {
            return FALLBACK_BACKGROUND;
        }
        int neutral = resolveSystemColor(context, "system_neutral1_800", FALLBACK_BACKGROUND);
        int primary = resolveSystemColor(context, "system_accent1_800", neutral);
        int resolved = blendAndLimit(neutral, primary, PRIMARY_TINT_FRACTION, MAX_CHANNEL);
        PixelAodLog.log("Pixel peek Material You background"
                + " neutral=#" + hexRgb(neutral)
                + " primary=#" + hexRgb(primary)
                + " resolved=#" + hexRgb(resolved)
                + " tint=" + PRIMARY_TINT_FRACTION);
        return resolved;
    }

    static CardColors cardColors(Context context) {
        if (context == null) {
            return resolveCardColors(true, FALLBACK_BACKGROUND,
                    FALLBACK_DARK_ACCENT, FALLBACK_DARK_PILL);
        }
        boolean nightMode = false;
        try {
            int uiMode = context.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK;
            nightMode = uiMode == Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignored) {
            nightMode = true;
        }
        if (nightMode) {
            int neutral = resolveSystemColor(context, "system_neutral1_800", FALLBACK_BACKGROUND);
            int primary = resolveSystemColor(context, "system_accent1_700", FALLBACK_DARK_ACCENT);
            int secondary = resolveSystemColor(context, "system_accent2_700", FALLBACK_DARK_PILL);
            return resolveCardColors(true, neutral, primary, secondary);
        }
        int neutral = resolveSystemColor(context, "system_neutral1_50", FALLBACK_LIGHT_NEUTRAL);
        int primary = resolveSystemColor(context, "system_accent1_600", FALLBACK_LIGHT_ACCENT);
        int secondary = resolveSystemColor(context, "system_accent2_100", FALLBACK_LIGHT_PILL);
        return resolveCardColors(false, neutral, primary, secondary);
    }

    static CardColors resolveCardColors(boolean nightMode, int neutralSurface,
            int primaryAccent, int secondaryPill) {
        if (nightMode) {
            int cardBg = blendAndLimit(neutralSurface, primaryAccent,
                    PRIMARY_TINT_FRACTION, MAX_CHANNEL);
            int pillBg = blendAndLimit(0xff3a404a, secondaryPill, 0.35f, 76);
            int avatarBg = blendAndLimit(0xff3c424c, primaryAccent, 0.45f, 88);
            return new CardColors(
                    cardBg,
                    0xfff2f2f4,
                    0xffc4c6d0,
                    pillBg,
                    0xffe3e7f0,
                    avatarBg,
                    0xfff2f2f4);
        }
        int cardBg = dimLightSurfaceForAod(neutralSurface, primaryAccent);
        int scaledSecondary = scaleRgb(secondaryPill, 0.90f);
        int pillBg = clampMaxChannelRange(
                blendRgb(0xffc7d1dd, scaledSecondary, 0.35f), 195, 224);
        int avatarBg = clampMaxChannelRange(
                blendRgb(0xffb4c0ce, primaryAccent, 0.35f), 172, 198);
        int fallbackIcon = (primaryAccent & 0x00ffffff) != 0
                ? (0xff000000 | (primaryAccent & 0x00ffffff)) : 0xff262d35;
        return new CardColors(
                cardBg,
                0xff22272d,
                0xff323840,
                pillBg,
                0xff262d35,
                avatarBg,
                fallbackIcon);
    }

    static boolean isNearWhiteAchromatic(int color) {
        int r = red(color);
        int g = green(color);
        int b = blue(color);
        int min = Math.min(r, Math.min(g, b));
        int max = Math.max(r, Math.max(g, b));
        return min >= 235 && (max - min) <= 20;
    }

    static boolean isNearBlackAchromatic(int color) {
        int r = red(color);
        int g = green(color);
        int b = blue(color);
        int min = Math.min(r, Math.min(g, b));
        int max = Math.max(r, Math.max(g, b));
        return max <= 40 && (max - min) <= 20;
    }

    static boolean isUsableAccentForCard(int accentColor, CardColors colors) {
        if ((accentColor & 0x00ffffff) == 0
                || isNearWhiteAchromatic(accentColor)
                || isNearBlackAchromatic(accentColor)) {
            return false;
        }
        if (colors != null) {
            int opaqueAccent = 0xff000000 | (accentColor & 0x00ffffff);
            if (contrastRatio(opaqueAccent, colors.cardBackground)
                    < MIN_ACCENT_CARD_CONTRAST_RATIO) {
                return false;
            }
        }
        return true;
    }

    static int resolveAvatarFallbackBackground(int accentColor, CardColors colors) {
        if (isUsableAccentForCard(accentColor, colors)) {
            return 0xff000000 | (accentColor & 0x00ffffff);
        }
        return colors != null ? colors.avatarFallbackBackground : FALLBACK_DARK_ACCENT;
    }

    static int resolveAvatarFallbackIconTint(int accentColor, CardColors colors) {
        int bgColor = resolveAvatarFallbackBackground(accentColor, colors);
        if (isUsableAccentForCard(accentColor, colors)) {
            return relativeLuminance(bgColor) >= LIGHT_ACCENT_LUMINANCE_THRESHOLD
                    ? DARK_ICON_ON_LIGHT_BG
                    : LIGHT_ICON_ON_DARK_BG;
        }
        int preferred = colors != null ? colors.avatarFallbackIcon : LIGHT_ICON_ON_DARK_BG;
        if (contrastRatio(bgColor, preferred) >= MIN_ICON_CONTRAST_RATIO) {
            return preferred;
        }
        return relativeLuminance(bgColor) >= LIGHT_ACCENT_LUMINANCE_THRESHOLD
                ? DARK_ICON_ON_LIGHT_BG
                : LIGHT_ICON_ON_DARK_BG;
    }

    static int resolveTransparentColorIconBacking(float meanIconLuminance, CardColors colors) {
        // Transparent colorful emblems (e.g. Gemini sparkle, Google colorful notification icons)
        // render directly on the card surface with no white backing disc. Only an extremely dark
        // emblem on a dark card gets a subtle dark tonal surface container (never bright white).
        if (colors != null
                && meanIconLuminance < VERY_DARK_COLOR_ICON_LUMINANCE_THRESHOLD
                && relativeLuminance(colors.cardBackground) < DARK_CARD_LUMINANCE_THRESHOLD) {
            return colors.avatarFallbackBackground;
        }
        return TRANSPARENT_ICON_NO_BACKING;
    }

    static float relativeLuminance(int color) {
        float r = linearizeChannel(red(color));
        float g = linearizeChannel(green(color));
        float b = linearizeChannel(blue(color));
        return (0.2126f * r) + (0.7152f * g) + (0.0722f * b);
    }

    static float contrastRatio(int colorA, int colorB) {
        float lumA = relativeLuminance(colorA);
        float lumB = relativeLuminance(colorB);
        float lighter = Math.max(lumA, lumB);
        float darker = Math.min(lumA, lumB);
        return (lighter + 0.05f) / (darker + 0.05f);
    }

    private static float linearizeChannel(int channel) {
        float srgb = clamp01(channel / 255f);
        if (srgb <= 0.04045f) {
            return srgb / 12.92f;
        }
        return (float) Math.pow((srgb + 0.055f) / 1.055f, 2.4f);
    }

    private static int dimLightSurfaceForAod(int neutralLight, int primaryAccent) {
        int tinted = blendRgb(neutralLight, primaryAccent, 0.015f);
        int scaled = scaleRgb(tinted, LIGHT_AOD_SURFACE_SCALE);
        return clampMaxChannelRange(scaled, LIGHT_SURFACE_MIN_CHANNEL, LIGHT_SURFACE_MAX_CHANNEL);
    }

    private static int blendRgb(int base, int overlay, float fraction) {
        float amount = clamp01(fraction);
        int r = blendChannel(red(base), red(overlay), amount);
        int g = blendChannel(green(base), green(overlay), amount);
        int b = blendChannel(blue(base), blue(overlay), amount);
        return argb(255, r, g, b);
    }

    private static int scaleRgb(int color, float scale) {
        int r = clampChannel(Math.round(red(color) * scale));
        int g = clampChannel(Math.round(green(color) * scale));
        int b = clampChannel(Math.round(blue(color) * scale));
        return argb(255, r, g, b);
    }

    private static int clampMaxChannelRange(int color, int minMaxChannel, int maxMaxChannel) {
        int r = red(color);
        int g = green(color);
        int b = blue(color);
        int max = Math.max(r, Math.max(g, b));
        if (max <= 0) {
            return argb(255, minMaxChannel, minMaxChannel, minMaxChannel);
        }
        if (max < minMaxChannel) {
            float scale = minMaxChannel / (float) max;
            r = clampChannel(Math.round(r * scale));
            g = clampChannel(Math.round(g * scale));
            b = clampChannel(Math.round(b * scale));
        } else if (max > maxMaxChannel) {
            float scale = maxMaxChannel / (float) max;
            r = clampChannel(Math.round(r * scale));
            g = clampChannel(Math.round(g * scale));
            b = clampChannel(Math.round(b * scale));
        }
        return argb(255, r, g, b);
    }

    static int blendAndLimit(int neutral, int primary, float fraction, int maxChannel) {
        float amount = clamp01(fraction);
        int red = blendChannel(red(neutral), red(primary), amount);
        int green = blendChannel(green(neutral), green(primary), amount);
        int blue = blendChannel(blue(neutral), blue(primary), amount);
        int maximum = Math.max(red, Math.max(green, blue));
        int boundedMax = Math.max(1, maxChannel);
        if (maximum > boundedMax) {
            float scale = boundedMax / (float) maximum;
            red = Math.round(red * scale);
            green = Math.round(green * scale);
            blue = Math.round(blue * scale);
        }
        return argb(255, red, green, blue);
    }

    private static int resolveSystemColor(Context context, String name, int fallback) {
        String[] packages = {"android", context.getPackageName(), "com.android.systemui"};
        for (String packageName : packages) {
            try {
                int id = context.getResources().getIdentifier(name, "color", packageName);
                if (id != 0) {
                    return context.getColor(id);
                }
            } catch (Throwable ignored) {
            }
        }
        return fallback;
    }

    private static int blendChannel(int start, int end, float amount) {
        return clampChannel(Math.round(start + ((end - start) * amount)));
    }

    private static int red(int color) {
        return (color >>> 16) & 0xff;
    }

    private static int green(int color) {
        return (color >>> 8) & 0xff;
    }

    private static int blue(int color) {
        return color & 0xff;
    }

    private static int argb(int alpha, int red, int green, int blue) {
        return (clampChannel(alpha) << 24)
                | (clampChannel(red) << 16)
                | (clampChannel(green) << 8)
                | clampChannel(blue);
    }

    private static int clampChannel(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private static String hexRgb(int color) {
        return String.format(java.util.Locale.US, "%06X", color & 0x00ffffff);
    }
}
