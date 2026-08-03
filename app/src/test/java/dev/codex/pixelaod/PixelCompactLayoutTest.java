package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class PixelCompactLayoutTest {
    @Test
    public void matchesTheReferenceCoordinatesOnTheOnePlus12Canvas() {
        float density = 4f;

        assertEquals(400, PixelCompactLayout.clockCenterX(1440, density));
        assertEquals(433, PixelCompactLayout.clockTop(3168, density));
        assertEquals(944, PixelCompactLayout.infoCenterX(1440, density));
        assertEquals(506, PixelCompactLayout.infoTop(3168, density));
        assertEquals(128, PixelCompactLayout.mediaLeft(density));
        assertEquals(808, PixelCompactLayout.mediaTop(3168));
    }

    @Test
    public void keepsClockAndInformationContentCenteredOnTheirAnchors() {
        float density = 4f;

        assertEquals(240, PixelCompactLayout.clockLeft(1440, 320, density));
        assertEquals(744, PixelCompactLayout.infoLeft(1440, 400, density));
    }

    @Test
    public void fallsBackToTheExistingDpCoordinatesUntilTheViewportIsMeasured() {
        PixelCompactLayout.Anchors anchors = PixelCompactLayout.anchors(0, 0, 320, 400, 4f);

        assertEquals(108, anchors.clockLeftPx);
        assertEquals(296, anchors.clockTopPx);
        assertEquals(136, anchors.infoLeftPx);
        assertEquals(600, anchors.infoTopPx);
        assertEquals(936, PixelCompactLayout.mediaTopForViewport(0, 4f));
    }
}
