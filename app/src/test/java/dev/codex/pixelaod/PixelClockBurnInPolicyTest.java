package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class PixelClockBurnInPolicyTest {
    private static final float EPS = 0.001f;

    @Test
    public void matchesNativeAospPeriodsAndMaxBounds() {
        assertEquals(83f, PixelClockBurnInPolicy.PERIOD_X_MINUTES, EPS);
        assertEquals(521f, PixelClockBurnInPolicy.PERIOD_Y_MINUTES, EPS);
        assertEquals(8f, PixelClockBurnInPolicy.NATIVE_MAX_OFFSET_X_DP, EPS);
        assertEquals(20f, PixelClockBurnInPolicy.NATIVE_MAX_OFFSET_Y_DP, EPS);
    }

    @Test
    public void zigzagMatchesAospTriangularWaveform() {
        assertEquals(0f, PixelClockBurnInPolicy.zigzag(0f, 30f, 83f), EPS);
        assertEquals(30f, PixelClockBurnInPolicy.zigzag(41.5f, 30f, 83f), EPS);
        assertEquals(15f, PixelClockBurnInPolicy.zigzag(20.75f, 30f, 83f), EPS);
        assertEquals(15f, PixelClockBurnInPolicy.zigzag(62.25f, 30f, 83f), EPS);
        assertEquals(0f, PixelClockBurnInPolicy.zigzag(83f, 30f, 83f), EPS);
    }

    @Test
    public void nativeOffsetStaysWithinNativeBoundsAndMovesOverFullCycle() {
        float density = 3.8f;
        float maxXPx = Math.round(8f * density);
        float maxYPx = Math.round(20f * density);
        float minSeenX = Float.MAX_VALUE;
        float maxSeenX = -Float.MAX_VALUE;
        float minSeenY = Float.MAX_VALUE;
        float maxSeenY = -Float.MAX_VALUE;
        int changesX = 0;
        float prevX = Float.NaN;

        for (int minute = 0; minute < 521; minute++) {
            long ts = minute * 60000L;
            PixelClockBurnInPolicy.Offset offset = PixelClockBurnInPolicy.computeNativeOffset(ts, density);
            assertEquals(Math.round(offset.xPx), offset.xPx, EPS);
            assertEquals(Math.round(offset.yPx), offset.yPx, EPS);
            assertTrue(Math.abs(offset.xPx) <= maxXPx + 1f);
            assertTrue(Math.abs(offset.yPx) <= maxYPx + 1f);
            minSeenX = Math.min(minSeenX, offset.xPx);
            maxSeenX = Math.max(maxSeenX, offset.xPx);
            minSeenY = Math.min(minSeenY, offset.yPx);
            maxSeenY = Math.max(maxSeenY, offset.yPx);
            if (!Float.isNaN(prevX) && offset.xPx != prevX) {
                changesX++;
            }
            prevX = offset.xPx;
        }

        assertTrue(minSeenX <= -(maxXPx - 2f));
        assertTrue(maxSeenX >= (maxXPx - 2f));
        assertTrue(minSeenY <= -(maxYPx - 2f));
        assertTrue(maxSeenY >= (maxYPx - 2f));
        assertTrue(changesX > 300);
        assertTrue(PixelClockGeometryPolicy.PARTIAL_CONTENT_X_DP - PixelClockBurnInPolicy.NATIVE_MAX_OFFSET_X_DP >= 24f);
    }
}
