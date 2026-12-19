package dev.codex.pixelaod;

/**
 * Pure policy governing smooth per-digit horizontal translation on minute ticks.
 *
 * <p>Enabled exclusively on the interactive lockscreen so proportional glyph width changes
 * (for example {@code 1 -> 2} or {@code 59 -> 00}) glide smoothly without waking AOD at high
 * refresh rates.</p>
 */
final class PixelClockDigitTransitionPolicy {
    static final long DURATION_MS = 380L;
    static final long EXIT_DURATION_MS = 240L;
    static final float ENTER_SCALE = 0.90f;
    static final float EXIT_SCALE = 0.90f;
    static final float TRAVEL_TEXT_SIZE_RATIO = 0.22f;
    static final float MIN_TRAVEL_DP = 12f;
    static final float MAX_TRAVEL_DP = 34f;

    private PixelClockDigitTransitionPolicy() {
    }

    static boolean shouldAnimateDigitTransition(boolean dozing, boolean surfaceVisible,
            boolean transitionActive, boolean fidgetInProgress, boolean chargeAnimationInProgress,
            boolean systemAnimationsEnabled, String previousTimeText, String nextTimeText) {
        if (dozing || !surfaceVisible || transitionActive || fidgetInProgress
                || chargeAnimationInProgress || !systemAnimationsEnabled) {
            return false;
        }
        if (previousTimeText == null || nextTimeText == null) {
            return false;
        }
        if (previousTimeText.length() != 4 || nextTimeText.length() != 4) {
            return false;
        }
        return !previousTimeText.equals(nextTimeText);
    }

    static boolean shouldAnimateDigitIndex(String previousTimeText, String nextTimeText,
            int index) {
        if (previousTimeText == null || nextTimeText == null) {
            return false;
        }
        if (previousTimeText.length() != 4 || nextTimeText.length() != 4) {
            return false;
        }
        if (index < 0 || index >= 4) {
            return false;
        }
        return previousTimeText.charAt(index) != nextTimeText.charAt(index);
    }

    static float verticalTravelPx(float scaledTextSizePx, float minPx, float maxPx) {
        float low = Math.max(0f, minPx);
        float high = Math.max(low, maxPx);
        float raw = Float.isFinite(scaledTextSizePx) && scaledTextSizePx > 0f
                ? scaledTextSizePx * TRAVEL_TEXT_SIZE_RATIO : low;
        return Math.max(low, Math.min(high, raw));
    }
}
