package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public final class PixelClockAppliedTargetPolicyTest {
    @Test
    public void identicalGlyphTargetIsStableAcrossNonAnimatingRefresh() {
        PixelClockAppliedTargetPolicy.Glyph first =
                PixelClockAppliedTargetPolicy.glyph(12.5f, 48f, 0.92f, 1f);
        PixelClockAppliedTargetPolicy.Glyph same =
                PixelClockAppliedTargetPolicy.glyph(12.5f, 48f, 0.92f, 1f);
        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
    }

    @Test
    public void positionScaleOrAlphaChangeProducesNewGlyphTarget() {
        PixelClockAppliedTargetPolicy.Glyph base =
                PixelClockAppliedTargetPolicy.glyph(12.5f, 48f, 0.92f, 1f);
        assertNotEquals(base, PixelClockAppliedTargetPolicy.glyph(13f, 48f, 0.92f, 1f));
        assertNotEquals(base, PixelClockAppliedTargetPolicy.glyph(12.5f, 49f, 0.92f, 1f));
        assertNotEquals(base, PixelClockAppliedTargetPolicy.glyph(12.5f, 48f, 1f, 1f));
        assertNotEquals(base, PixelClockAppliedTargetPolicy.glyph(12.5f, 48f, 0.92f, 0f));
    }

    @Test
    public void identicalInformationTargetDoesNotNeedToCancelRunningMotion() {
        PixelClockAppliedTargetPolicy.Information first =
                PixelClockAppliedTargetPolicy.information(30f, 240f, 1f);
        PixelClockAppliedTargetPolicy.Information same =
                PixelClockAppliedTargetPolicy.information(30f, 240f, 1f);
        assertEquals(first, same);
        assertNotEquals(first, PixelClockAppliedTargetPolicy.information(30f, 241f, 1f));
    }
}
