package dev.codex.pixelaod;

/** Pure timing contract for the independently animated morph colon alpha. */
final class PixelClockColonAnimationPolicy {
    private PixelClockColonAnimationPolicy() {
    }

    static long alphaStartDelay(float targetAlpha, float currentAlpha, long durationMillis) {
        return targetAlpha > currentAlpha
                ? (long) (durationMillis * PixelClockPresentationModel.COLON_START_FRACTION)
                : 0L;
    }

    static long alphaDuration(long durationMillis) {
        return Math.max(1L,
                (long) (durationMillis * PixelClockPresentationModel.COLON_DURATION_FRACTION));
    }
}
