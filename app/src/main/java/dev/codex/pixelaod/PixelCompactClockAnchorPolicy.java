package dev.codex.pixelaod;

/** Stable compact-clock centering independent of the current time digits. */
final class PixelCompactClockAnchorPolicy {
    static final String ANCHOR_DIGIT = "8";
    private static final int DIGIT_COUNT = 4;

    private PixelCompactClockAnchorPolicy() {
    }

    static float centeredStart(float centerX, float anchorDigitAdvance, float colonAdvance,
            float tracking, float colonTracking) {
        float stableWidth = Math.max(0f, anchorDigitAdvance) * DIGIT_COUNT;
        float contentWidth = stableWidth
                + Math.max(0f, colonAdvance)
                + tracking * 2f
                + colonTracking * 2f;
        return centerX - contentWidth / 2f;
    }

    /**
     * Android 17 FlexClockTextView lays out compact clock glyphs sequentially by their natural
     * proportional (pnum) font advances with zero artificial tracking or per-digit trim offsets.
     * Returns {x0, x1, x2, x3, colonX} matching GlyphTarget order.
     */
    static float[] resolveProportionalLinePositions(float centerX, float[] digitAdvances,
            float colonAdvance) {
        float a0 = digitAdvances != null && digitAdvances.length > 0
                ? Math.max(0f, digitAdvances[0]) : 0f;
        float a1 = digitAdvances != null && digitAdvances.length > 1
                ? Math.max(0f, digitAdvances[1]) : 0f;
        float a2 = digitAdvances != null && digitAdvances.length > 2
                ? Math.max(0f, digitAdvances[2]) : 0f;
        float a3 = digitAdvances != null && digitAdvances.length > 3
                ? Math.max(0f, digitAdvances[3]) : 0f;
        float ac = Math.max(0f, colonAdvance);
        float totalAdvance = a0 + a1 + ac + a2 + a3;
        float start = centerX - totalAdvance * 0.5f;
        float x0 = start;
        float x1 = x0 + a0;
        float colonX = x1 + a1;
        float x2 = colonX + ac;
        float x3 = x2 + a2;
        return new float[]{x0, x1, x2, x3, colonX};
    }
}
