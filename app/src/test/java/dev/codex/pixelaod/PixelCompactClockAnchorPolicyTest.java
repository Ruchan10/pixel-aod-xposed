package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class PixelCompactClockAnchorPolicyTest {
    private static final float EPSILON = 0.0001f;

    @Test
    public void stableAnchorMatchesFourEightReferenceWidth() {
        assertEquals(165f, PixelCompactClockAnchorPolicy.centeredStart(
                360f, 100f, 20f, -10f, -5f), EPSILON);
    }

    @Test
    public void opticalDigitCorrectionsDoNotMoveTheOverallCenterAnchor() {
        float zeroLeft = PixelClockGlyphCorrection.leftTrimOffset('0', 100f);
        float oneRight = PixelClockGlyphCorrection.rightSideExpansion('1', 100f);
        assertEquals(-5f, zeroLeft, EPSILON);
        assertEquals(9f, oneRight, EPSILON);
        assertEquals(165f, PixelCompactClockAnchorPolicy.centeredStart(
                360f, 100f, 20f, -10f, -5f), EPSILON);
    }

    @Test
    public void anchorDigitRemainsEightForDesignScale() {
        assertEquals("8", PixelCompactClockAnchorPolicy.ANCHOR_DIGIT);
    }
}
