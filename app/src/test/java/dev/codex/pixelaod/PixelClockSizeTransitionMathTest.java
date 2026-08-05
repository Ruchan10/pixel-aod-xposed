package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class PixelClockSizeTransitionMathTest {
    @Test
    public void eachGlyphMovesTowardItsOwnTargetInsteadOfScalingAsOneBlock() {
        PixelClockSizeTransitionMath.Element from =
                new PixelClockSizeTransitionMath.Element(100f, 200f, 56f, 1f);
        PixelClockSizeTransitionMath.Element topTarget =
                new PixelClockSizeTransitionMath.Element(300f, 400f, 150f, 1f);
        PixelClockSizeTransitionMath.Element bottomTarget =
                new PixelClockSizeTransitionMath.Element(300f, 700f, 150f, 1f);

        PixelClockSizeTransitionMath.Frame top =
                PixelClockSizeTransitionMath.frame(from, topTarget, 0.5f);
        PixelClockSizeTransitionMath.Frame bottom =
                PixelClockSizeTransitionMath.frame(from, bottomTarget, 0.5f);

        assertEquals(200f, top.centerX, 0.001f);
        assertEquals(300f, top.centerY, 0.001f);
        assertEquals(450f, bottom.centerY, 0.001f);
        assertEquals(103f / 56f, top.scaleFromSource, 0.001f);
    }

    @Test
    public void colonFadesOutAtTheStartOfCompactToLarge() {
        assertEquals(1f, PixelClockSizeTransitionMath.colonAlpha(1f, 0f, 0f), 0.001f);
        assertEquals(0.5f, PixelClockSizeTransitionMath.colonAlpha(1f, 0f, 0.11f), 0.001f);
        assertEquals(0f, PixelClockSizeTransitionMath.colonAlpha(1f, 0f, 0.22f), 0.001f);
        assertEquals(0f, PixelClockSizeTransitionMath.colonAlpha(1f, 0f, 0.8f), 0.001f);
    }

    @Test
    public void colonWaitsBeforeAppearingDuringLargeToCompact() {
        assertEquals(0f, PixelClockSizeTransitionMath.colonAlpha(0f, 1f, 0.51f), 0.001f);
        assertEquals(0.5f, PixelClockSizeTransitionMath.colonAlpha(0f, 1f, 0.63f), 0.001f);
        assertEquals(1f, PixelClockSizeTransitionMath.colonAlpha(0f, 1f, 0.74f), 0.001f);
    }

    @Test
    public void runtimeColonPathAppliesEasingInsideThePixelTimingWindow() {
        assertEquals(0.25f, PixelClockSizeTransitionMath.colonAlpha(
                0f, 1f, 0.63f, progress -> progress * progress), 0.001f);
    }

    @Test
    public void trailingTrackingDoesNotMoveThePaintedGlyphCenter() {
        float referenceAdvance = 40f;
        float cellAdvanceWithTracking = 34f;

        assertEquals(120f, PixelClockSizeTransitionMath.glyphCenter(100f, referenceAdvance),
                0.001f);
        assertFalse(Math.abs(117f - PixelClockSizeTransitionMath.glyphCenter(
                100f, referenceAdvance)) < 0.001f);
        assertEquals(134f, 100f + cellAdvanceWithTracking, 0.001f);
    }

    @Test
    public void onlyLargeSmallChangesNeedTheGlyphTransaction() {
        assertTrue(PixelClockSizeTransitionMath.isSizeChange(false, true));
        assertTrue(PixelClockSizeTransitionMath.isSizeChange(true, false));
        assertFalse(PixelClockSizeTransitionMath.isSizeChange(false, false));
        assertFalse(PixelClockSizeTransitionMath.isSizeChange(true, true));
    }

    @Test
    public void sceneSizeRequestIsRejectedWhenActualSourceAlreadyMatchesTarget() {
        assertFalse(PixelClockSizeTransitionMath.shouldRunActualSizeTransition(
                true, false, false));
        assertFalse(PixelClockSizeTransitionMath.shouldRunActualSizeTransition(
                true, true, true));
    }

    @Test
    public void actualSizeDifferenceStillRunsTheRequestedTransaction() {
        assertTrue(PixelClockSizeTransitionMath.shouldRunActualSizeTransition(
                true, false, true));
        assertTrue(PixelClockSizeTransitionMath.shouldRunActualSizeTransition(
                true, true, false));
        assertFalse(PixelClockSizeTransitionMath.shouldRunActualSizeTransition(
                false, false, true));
    }

    @Test
    public void sameSurfaceLargeSmallChangesUseTheGlyphTransaction() {
        assertTrue(PixelClockSizeTransitionMath.isSameSurfaceSizeChange(
                true, true, false, true));
        assertTrue(PixelClockSizeTransitionMath.isSameSurfaceSizeChange(
                false, false, true, false));
    }

    @Test
    public void crossSurfaceChangesDoNotUseTheGlyphTransaction() {
        assertFalse(PixelClockSizeTransitionMath.isSameSurfaceSizeChange(
                true, false, false, true));
        assertFalse(PixelClockSizeTransitionMath.isSameSurfaceSizeChange(
                false, true, true, false));
        assertFalse(PixelClockSizeTransitionMath.isSameSurfaceSizeChange(
                true, false, false, false));
    }

    @Test
    public void stalePresentationMorphCannotReapplyAfterSurfaceReuse() {
        assertTrue(PixelClockSizeTransitionMath.isPresentationMorphCurrent(7L, 7L));
        assertFalse(PixelClockSizeTransitionMath.isPresentationMorphCurrent(6L, 7L));
    }
}
