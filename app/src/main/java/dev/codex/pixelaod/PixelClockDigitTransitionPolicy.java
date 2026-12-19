package dev.codex.pixelaod;

/**
 * Pure policy governing smooth per-digit horizontal translation on minute ticks.
 *
 * <p>Enabled exclusively on the interactive lockscreen so proportional glyph width changes
 * (for example {@code 1 -> 2} or {@code 59 -> 00}) glide smoothly without waking AOD at high
 * refresh rates.</p>
 */
final class PixelClockDigitTransitionPolicy {
    static final long DURATION_MS = 320L;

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
}
