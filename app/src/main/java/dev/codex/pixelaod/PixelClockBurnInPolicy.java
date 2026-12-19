package dev.codex.pixelaod;

// Pure AOSP-standard AOD burn-in protection policy.
// Matches AOSP BurnInHelper.kt prime oscillation periods (83 min X, 521 min Y)
// and native Android/ColorOS BurnInProtectionHelper bounds (+/-15 dp X, +/-20 dp Y),
// snapped to whole pixels to prevent subpixel glyph blur on OLED panels.
final class PixelClockBurnInPolicy {
    static final float PERIOD_X_MINUTES = PixelClockGeometryPolicy.BURN_IN_X_PERIOD_MINUTES;
    static final float PERIOD_Y_MINUTES = PixelClockGeometryPolicy.BURN_IN_Y_PERIOD_MINUTES;
    static final float PERIOD_SCALE_MINUTES = 181f;

    // Matches AOSP burn_in_prevention_offset_x and OnePlus 12 BurnInProtectionHelper.
    static final float NATIVE_MAX_OFFSET_X_DP = 15f;
    // Matches AOSP burn_in_prevention_offset_y and OnePlus 12 BurnInProtectionHelper.
    static final float NATIVE_MAX_OFFSET_Y_DP = 20f;

    private static final float MILLIS_PER_MINUTE = 60000f;

    static final class Offset {
        static final Offset ZERO = new Offset(0f, 0f);

        final float xPx;
        final float yPx;

        Offset(float xPx, float yPx) {
            this.xPx = xPx;
            this.yPx = yPx;
        }
    }

    private PixelClockBurnInPolicy() {
    }

    static Offset computeNativeOffset(long wallTimeMillis, float density) {
        return computeOffset(wallTimeMillis, density, NATIVE_MAX_OFFSET_X_DP, NATIVE_MAX_OFFSET_Y_DP);
    }

    static Offset computeOffset(long wallTimeMillis, float density,
            float maxOffsetXdp, float maxOffsetYdp) {
        if (density <= 0f) {
            return Offset.ZERO;
        }
        float maxXPx = Math.max(0f, maxOffsetXdp) * density;
        float maxYPx = Math.max(0f, maxOffsetYdp) * density;
        float xPx = computeCenteredOffsetPx(wallTimeMillis, maxXPx, PERIOD_X_MINUTES);
        float yPx = computeCenteredOffsetPx(wallTimeMillis, maxYPx, PERIOD_Y_MINUTES);
        return new Offset(xPx, yPx);
    }

    static float computeCenteredOffsetPx(long wallTimeMillis, float maxOffsetPx,
            float periodMinutes) {
        if (maxOffsetPx <= 0f || periodMinutes <= 0f) {
            return 0f;
        }
        float minutes = wallTimeMillis / MILLIS_PER_MINUTE;
        float shifted = zigzag(minutes, maxOffsetPx * 2f, periodMinutes) - maxOffsetPx;
        return Math.round(shifted);
    }

    // Exact AOSP BurnInHelper.zigzag(x, amplitude, period) triangular wave.
    static float zigzag(float x, float amplitude, float period) {
        if (amplitude <= 0f || period <= 0f) {
            return 0f;
        }
        float wrapped = x % period;
        if (wrapped < 0f) {
            wrapped += period;
        }
        float phase = wrapped / (period / 2f);
        float interpolation = phase <= 1f ? phase : 2f - phase;
        return amplitude * interpolation;
    }
}
