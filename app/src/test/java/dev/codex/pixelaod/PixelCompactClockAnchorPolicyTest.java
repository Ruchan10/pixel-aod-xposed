package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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
                360f, 100f, 10f * 2f, -10f, -5f), EPSILON);
    }

    @Test
    public void anchorDigitRemainsEightForDesignScale() {
        assertEquals("8", PixelCompactClockAnchorPolicy.ANCHOR_DIGIT);
    }

    @Test
    public void android17CompactClockUsesProportionalAdvancesAndClearsOnePlus12DateAtMidnight() {
        assertEquals("", PixelClockFontPolicy.glyphFontFeatureSettings(false));
        assertEquals(PixelClockFontPolicy.TABULAR_NUMBERS,
                PixelClockFontPolicy.glyphFontFeatureSettings(true));

        // Measured Google Sans Flex pnum advances at 1440px (294.4px = 0.47 * 0.435 * 1440) for 00:05:
        // '0' = 180.6px (inkLeft=10.5px), '5' = 165.0px, ':' = 71.4px
        float[] advances0005 = new float[]{180.6f, 180.6f, 180.6f, 165.0f};
        float colonAdvance = 71.4f;
        float[] xs = PixelCompactClockAnchorPolicy.resolveProportionalLinePositions(
                456f, advances0005, colonAdvance);

        assertEquals(180.6f, xs[1] - xs[0], EPSILON);
        assertEquals(180.6f, xs[4] - xs[1], EPSILON);
        assertEquals(colonAdvance, xs[2] - xs[4], EPSILON);
        assertEquals(180.6f, xs[3] - xs[2], EPSILON);

        float dpPx = PixelDesignMetricsPolicy.pixelsPerDesignDp(1440, 1440);
        float shift = PixelClockGeometryPolicy.resolveCompactAodClockAlignmentShift(
                1440f, xs[0], xs[3] + advances0005[3],
                10.5f, Math.round(PixelClockGeometryPolicy.AOD_SMALL_PAINTED_LEADING_DP * dpPx),
                false);
        float clockLeft = xs[0] + shift;
        float clockRight = xs[3] + shift + advances0005[3];
        float dndPlusDateWidth = 431f;
        float minInfoStart = Math.round(16f * dpPx);
        float maxInfoStart = 1440f - minInfoStart - dndPlusDateWidth;
        float dateX = PresentationLayoutDirectionPolicy.adjacentCompactInformationStart(
                dndPlusDateWidth, clockLeft, clockRight,
                Math.round(PixelClockGeometryPolicy.COMPACT_CLOCK_INFO_MIN_GAP_DP * dpPx),
                minInfoStart, maxInfoStart, false);

        assertTrue("Midnight 00:05 with DND + Date must not hit right-edge viewport clamp",
                dateX < maxInfoStart - 15f);
        assertTrue("Midnight 00:05 right margin must leave > 20dp breathing room",
                1440f - (dateX + dndPlusDateWidth) > 20f * dpPx);
    }
}
