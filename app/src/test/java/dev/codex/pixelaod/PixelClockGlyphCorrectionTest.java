package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class PixelClockGlyphCorrectionTest {
    private static final float EPSILON = 0.0001f;

    @Test
    public void zeroUsesReferenceNegativeTrimOnBothSides() {
        assertEquals(-5f,
                PixelClockGlyphCorrection.leftTrimOffset('0', 100f), EPSILON);
        assertEquals(-5f,
                PixelClockGlyphCorrection.rightSideExpansion('0', 100f), EPSILON);
    }

    @Test
    public void oneUsesReferenceAsymmetricTrimAndExpansion() {
        assertEquals(6f,
                PixelClockGlyphCorrection.leftTrimOffset('1', 100f), EPSILON);
        assertEquals(9f,
                PixelClockGlyphCorrection.rightSideExpansion('1', 100f), EPSILON);
    }

    @Test
    public void localizedZeroAndOneKeepTheSameOpticalCorrections() {
        assertEquals(-5f,
                PixelClockGlyphCorrection.leftTrimOffset('٠', 100f), EPSILON);
        assertEquals(-5f,
                PixelClockGlyphCorrection.rightSideExpansion('۰', 100f), EPSILON);
        assertEquals(6f,
                PixelClockGlyphCorrection.leftTrimOffset('١', 100f), EPSILON);
        assertEquals(9f,
                PixelClockGlyphCorrection.rightSideExpansion('۱', 100f), EPSILON);
    }

    @Test
    public void otherDigitsHaveNoCorrection() {
        assertEquals(0f,
                PixelClockGlyphCorrection.leftTrimOffset('8', 100f), EPSILON);
        assertEquals(0f,
                PixelClockGlyphCorrection.rightSideExpansion('8', 100f), EPSILON);
    }
}
