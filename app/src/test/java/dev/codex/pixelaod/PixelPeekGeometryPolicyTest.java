package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class PixelPeekGeometryPolicyTest {
    @Test
    public void compactAodWithSuppressedIconRowStartsDirectlyBelowClockCluster() {
        // CPH2573 at 640 dpi (4x): compact clock + date/weather ends around y=732 px (183 dp).
        assertEquals(804f, PixelPeekGeometryPolicy.resolveCardTopPx(
                4f, 3168, 732f), 0.001f);
    }

    @Test
    public void earlyVendorCallbackUsesAndroid17CompactFallback() {
        // MIN_CARD_TOP_DP = 200 dp => 800 px at 4x density.
        assertEquals(800f, PixelPeekGeometryPolicy.resolveCardTopPx(
                4f, 3168, 0f), 0.001f);
    }

    @Test
    public void lowerContextualOrMediaContentPushesPeekFurtherDown() {
        assertEquals(1272f, PixelPeekGeometryPolicy.resolveCardTopPx(
                4f, 3168, 1200f), 0.001f);
    }

    @Test
    public void cardCannotConsumeBatterySafeArea() {
        // 3168 - (104 + 96) * 4 = 2368 px.
        assertEquals(2368f, PixelPeekGeometryPolicy.resolveCardTopPx(
                4f, 3168, 3000f), 0.001f);
    }
}