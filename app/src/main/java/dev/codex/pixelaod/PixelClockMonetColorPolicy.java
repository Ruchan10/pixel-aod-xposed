package dev.codex.pixelaod;

// Resolves Android 17 Tone 90 Monet clock accent color, with WallpaperColors fallback for ROMs
// such as ColorOS where android.R.color.system_accent1_100 resolves to near-white.
final class PixelClockMonetColorPolicy {
    static final int ACHROMATIC_CHANNEL_SPREAD_THRESHOLD = 18;
    static final int NEUTRAL_TONE_90 = 0xFFE8EAED;
    private static final double TONE_90_LINEAR_LUMA = 0.7630;
    private static final double MAX_CHROMA_MIX = 0.50;
    private static final double GAMUT_SAFETY_SCALE = 0.92;

    private PixelClockMonetColorPolicy() {
    }

    static boolean isAchromatic(int argb) {
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return (max - min) <= ACHROMATIC_CHANNEL_SPREAD_THRESHOLD;
    }

    // Prefers Android 15+ full-chroma system_accent1_100_light (Chroma 32, matching AOSP
    // lockscreen clock) over theme-sensitive system_accent1_100 (which maps to desaturated
    // system_accent1_100_dark inside dark SystemUI/Keyguard contexts).
    static int selectSystemTone90(int lightTone90, int defaultTone90) {
        if (lightTone90 != 0 && !isAchromatic(ensureOpaque(lightTone90))) {
            return ensureOpaque(lightTone90);
        }
        if (defaultTone90 != 0 && !isAchromatic(ensureOpaque(defaultTone90))) {
            return ensureOpaque(defaultTone90);
        }
        if (lightTone90 != 0) {
            return ensureOpaque(lightTone90);
        }
        return defaultTone90 != 0 ? ensureOpaque(defaultTone90) : 0;
    }

    // Resolves Tone 90 clock color: preserves chromatic system_accent1_100_light/100 when
    // available, otherwise derives Material 3 Tone 90 from the wallpaper seed color when ColorOS
    // drops system Monet.
    static int resolveClockMonetTone90(int systemTone90, int wallpaperSeedColor, int fallbackColor) {
        int opaqueSystem = ensureOpaque(systemTone90);
        if (systemTone90 != 0 && !isAchromatic(opaqueSystem)) {
            return opaqueSystem;
        }
        if (wallpaperSeedColor != 0 && !isAchromatic(wallpaperSeedColor)) {
            return deriveTone90FromSeed(wallpaperSeedColor);
        }
        if (systemTone90 != 0) {
            return opaqueSystem;
        }
        return ensureOpaque(fallbackColor);
    }

    // Derives a Material 3 Tone 90 pastel (CIE L*=90 relative luminance ~0.763) from a seed color.
    static int deriveTone90FromSeed(int seedColor) {
        if (seedColor == 0 || isAchromatic(seedColor)) {
            return NEUTRAL_TONE_90;
        }
        double r = ((seedColor >>> 16) & 0xFF) / 255.0;
        double g = ((seedColor >>> 8) & 0xFF) / 255.0;
        double b = (seedColor & 0xFF) / 255.0;
        double max = Math.max(r, Math.max(g, b));
        double min = Math.min(r, Math.min(g, b));
        double delta = max - min;
        if (delta <= 1e-6 || max <= 1e-6) {
            return NEUTRAL_TONE_90;
        }
        double saturation = delta / max;
        double hueDeg;
        if (max == r) {
            hueDeg = 60.0 * (((g - b) / delta) % 6.0);
        } else if (max == g) {
            hueDeg = 60.0 * (((b - r) / delta) + 2.0);
        } else {
            hueDeg = 60.0 * (((r - g) / delta) + 4.0);
        }
        if (hueDeg < 0.0) {
            hueDeg += 360.0;
        }

        double[] pureHueSrgb = hueToPureSrgb(hueDeg);
        double hr = srgbToLinear(pureHueSrgb[0]);
        double hg = srgbToLinear(pureHueSrgb[1]);
        double hb = srgbToLinear(pureHueSrgb[2]);
        double hueLuma = 0.2126 * hr + 0.7152 * hg + 0.0722 * hb;

        double dr = hr - hueLuma;
        double dg = hg - hueLuma;
        double db = hb - hueLuma;
        double tMax = Math.min(maxGamutMix(dr), Math.min(maxGamutMix(dg), maxGamutMix(db)));
        double satScale = Math.min(1.0, saturation / 0.35);
        double desiredMix = MAX_CHROMA_MIX * satScale;
        double mix = Math.max(0.0, Math.min(desiredMix, tMax * GAMUT_SAFETY_SCALE));

        int outR = linearToSrgbByte(TONE_90_LINEAR_LUMA + mix * dr);
        int outG = linearToSrgbByte(TONE_90_LINEAR_LUMA + mix * dg);
        int outB = linearToSrgbByte(TONE_90_LINEAR_LUMA + mix * db);
        return 0xFF000000 | (outR << 16) | (outG << 8) | outB;
    }

    private static double maxGamutMix(double channelDelta) {
        if (channelDelta > 1e-6) {
            return (1.0 - TONE_90_LINEAR_LUMA) / channelDelta;
        }
        if (channelDelta < -1e-6) {
            return -TONE_90_LINEAR_LUMA / channelDelta;
        }
        return 1.0;
    }

    private static double[] hueToPureSrgb(double hueDeg) {
        double sector = hueDeg / 60.0;
        double x = 1.0 - Math.abs((sector % 2.0) - 1.0);
        if (sector < 1.0) {
            return new double[] {1.0, x, 0.0};
        } else if (sector < 2.0) {
            return new double[] {x, 1.0, 0.0};
        } else if (sector < 3.0) {
            return new double[] {0.0, 1.0, x};
        } else if (sector < 4.0) {
            return new double[] {0.0, x, 1.0};
        } else if (sector < 5.0) {
            return new double[] {x, 0.0, 1.0};
        } else {
            return new double[] {1.0, 0.0, x};
        }
    }

    private static double srgbToLinear(double c) {
        if (c <= 0.04045) {
            return c / 12.92;
        }
        return Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int linearToSrgbByte(double linear) {
        double clamped = Math.max(0.0, Math.min(1.0, linear));
        double srgb;
        if (clamped <= 0.0031308) {
            srgb = 12.92 * clamped;
        } else {
            srgb = 1.055 * Math.pow(clamped, 1.0 / 2.4) - 0.055;
        }
        int value = (int) Math.round(srgb * 255.0);
        return Math.max(0, Math.min(255, value));
    }

    private static int ensureOpaque(int argb) {
        return argb | 0xFF000000;
    }
}
