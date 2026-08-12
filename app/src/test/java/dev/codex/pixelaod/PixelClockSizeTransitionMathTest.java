package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.widget.TextView;

import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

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
    public void allFourPaintedDigitCentersFollowTheirOwnSourceAndTargetPaths() {
        PixelClockSizeTransitionMath.Element[] source = {
                new PixelClockSizeTransitionMath.Element(120f, 200f, 150f, 1f),
                new PixelClockSizeTransitionMath.Element(280f, 200f, 150f, 1f),
                new PixelClockSizeTransitionMath.Element(120f, 430f, 150f, 1f),
                new PixelClockSizeTransitionMath.Element(280f, 430f, 150f, 1f)
        };
        PixelClockSizeTransitionMath.Element[] target = {
                new PixelClockSizeTransitionMath.Element(420f, 680f, 56f, 1f),
                new PixelClockSizeTransitionMath.Element(520f, 680f, 56f, 1f),
                new PixelClockSizeTransitionMath.Element(420f, 760f, 56f, 1f),
                new PixelClockSizeTransitionMath.Element(520f, 760f, 56f, 1f)
        };
        float[] expectedX = {270f, 400f, 270f, 400f};
        float[] expectedY = {440f, 440f, 595f, 595f};

        for (int index = 0; index < source.length; index++) {
            PixelClockSizeTransitionMath.Frame frame = PixelClockSizeTransitionMath.frame(
                    source[index], target[index], 0.5f);
            assertEquals(expectedX[index], frame.centerX, 0.001f);
            assertEquals(expectedY[index], frame.centerY, 0.001f);
        }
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
    public void redirectedMotionStartsExactlyAtCurrentFrameAndGetsFreshEaseOut() {
        PixelClockSizeTransitionMath.Easing easeOut =
                progress -> 1f - ((1f - progress) * (1f - progress));

        assertEquals(0.92f, PixelClockSizeTransitionMath.redirectedMotionProgress(
                0.80f, 0.80f, 0f, 0.92f, 0f, easeOut), 0.001f);
        assertEquals(0f, PixelClockSizeTransitionMath.redirectedMotionProgress(
                0f, 0.80f, 0f, 0.92f, 0f, easeOut), 0.001f);
        // Ten percent into the reversed driver has already covered 19% of the visual segment.
        // Evaluating the original ease-out backwards would instead remain in its slow tail.
        assertEquals(0.7452f, PixelClockSizeTransitionMath.redirectedMotionProgress(
                0.72f, 0.80f, 0f, 0.92f, 0f, easeOut), 0.001f);
    }

    @Test
    public void paintedCenterUsesActualInkBoundsInsteadOfCellTracking() {
        assertEquals(120f, PixelClockSizeTransitionMath.paintedBoundsCenter(100f, 140f),
                0.001f);
        assertFalse(Math.abs(117f - PixelClockSizeTransitionMath.paintedBoundsCenter(
                100f, 140f)) < 0.001f);
        assertEquals(134f, PixelClockSizeTransitionMath.paintedBoundsCenter(117f, 151f),
                0.001f);
    }

    @Test
    public void largeTwoLineGlyphUsesItsPaintedBoundsInsteadOfTheLineBoxCenter() {
        float lineBoxCenter = 80f;
        float paintedLeft = 106f;
        float paintedRight = 130f;

        assertEquals(118f, PixelClockSizeTransitionMath.paintedBoundsCenter(
                paintedLeft, paintedRight), 0.001f);
        assertFalse(Math.abs(lineBoxCenter - PixelClockSizeTransitionMath.paintedBoundsCenter(
                paintedLeft, paintedRight)) < 0.001f);
    }

    @Test
    public void replacementSpanPaintedCenterIncludesItsWeightOffset() {
        assertEquals(103f, PixelClockSizeTransitionMath.replacementSpanPaintOrigin(
                100f, 40f, 34f), 0.001f);
        assertEquals(113f, PixelClockSizeTransitionMath.paintedGlyphCenter(
                100f, 40f, 34f, 0f, 20f), 0.001f);
        assertEquals(61f, PixelClockSizeTransitionMath.paintedBaselineCenter(
                118f, -111f, -3f), 0.001f);
    }

    @Test
    public void clockDigitHorizontalOwnerIsFixedAdvanceCellNotChangingInkBounds() {
        float cellCenter = PixelClockSizeTransitionMath.fixedGlyphCellCenter(100f, 40f);
        assertEquals(120f, cellCenter, 0.001f);

        // The same fixed cell can contain very different variable-font ink. Neither shape is
        // allowed to move the slot that Pixel-style per-digit motion interpolates.
        float narrowInkCenter = PixelClockSizeTransitionMath.paintedGlyphCenter(
                100f, 40f, 28f, 1f, 17f);
        float wideInkCenter = PixelClockSizeTransitionMath.paintedGlyphCenter(
                100f, 40f, 38f, -1f, 31f);
        assertFalse(Math.abs(narrowInkCenter - wideInkCenter) < 0.001f);
        assertEquals(120f, PixelClockSizeTransitionMath.fixedGlyphCellCenter(
                100f, 40f), 0.001f);
    }

    @Test
    public void shortInformationBoxUsesTextViewsClampedVerticalBaseline() {
        // A 50 px font line cannot be vertically centred inside a 30 px overlay box. TextView
        // pins the line to the top, producing baseline 40; the old unconditional centre formula
        // produced baseline 30 and rendered the weather temperature 10 px too low.
        assertEquals(40f, PixelClockSizeTransitionMath.centeredTextBaseline(
                30f, -40f, 10f), 0.001f);
        assertEquals(50f, PixelClockSizeTransitionMath.centeredTextBaseline(
                70f, -40f, 10f), 0.001f);
    }

    @Test
    public void asymmetricDigitAndLeadingWeatherIconStayOnTheirVisualCentersAfterWeightChange() {
        // The narrow painted "1" sits left of the cell center. The clone must pivot at its
        // painted center, not at the 100 px overlay box center, before scaling it.
        float digitVisualOffset = PixelClockSizeTransitionMath.visualContentOffset(
                100f, 60f, 2f, 32f);
        assertEquals(37f, digitVisualOffset, 0.001f);
        assertEquals(363f, PixelClockSizeTransitionMath.positionForVisualCenter(
                400f, digitVisualOffset), 0.001f);

        // A leading weather glyph and its text form one visual union. A heavier target font
        // changes the text advance but must still land at exactly the requested center.
        float weatherVisualOffset = PixelClockSizeTransitionMath.visualContentOffset(
                180f, 136f, 0f, 132f);
        assertEquals(88f, weatherVisualOffset, 0.001f);
        assertEquals(512f, PixelClockSizeTransitionMath.positionForVisualCenter(
                600f, weatherVisualOffset), 0.001f);
    }

    @Test
    public void informationRowsInterpolateTextMetricsWithoutAffineDrawableScaling() {
        PixelClockSizeTransitionMath.InfoFrame halfway =
                PixelClockSizeTransitionMath.informationFrame(
                        new PixelClockSizeTransitionMath.Element(100f, 300f, 80f, 1f),
                        new PixelClockSizeTransitionMath.Element(200f, 100f, 64f, 1f),
                        0.5f);

        assertEquals(150f, halfway.centerX, 0.001f);
        assertEquals(200f, halfway.centerY, 0.001f);
        assertEquals(72f, halfway.textSizePx, 0.001f);
        // The weather icon is 15 dp in both scenes. It must remain 15 dp at every frame,
        // rather than inheriting the 0.9x TextView scale used by the old renderer.
        assertEquals(60, PixelClockSizeTransitionMath.interpolatedDimension(60, 60, 0.5f));
        assertEquals(54, PixelClockSizeTransitionMath.interpolatedDimension(60, 48, 0.5f));
    }

    @Test
    public void fixedCellWeatherTrackScalesOneStableSourceCorridor() {
        PixelClockSizeTransitionMath.InfoFrame halfway =
                PixelClockSizeTransitionMath.informationFrame(
                        new PixelClockSizeTransitionMath.Element(100f, 300f, 20f, 1f),
                        new PixelClockSizeTransitionMath.Element(200f, 100f, 16f, 1f),
                        0.5f);

        // The 20 px source cells remain intact: their complete corridor is transformed by 0.9,
        // rather than rebuilding and rounding each of 3 / 1 / degree at an 18 px text size.
        assertEquals(0.9f, PixelClockSizeTransitionMath.fixedCellTextScale(20f,
                halfway.textSizePx), 0.001f);
        assertEquals(0.8f, PixelClockSizeTransitionMath.fixedCellTextScale(20f, 16f), 0.001f);
    }

    @Test
    public void compiledTransitionLayerUsesPlatformTextViewClones() {
        Class<?> layer = PixelClockSizeTransitionLayer.class;

        assertEquals(TextView[].class, declaredField(layer, "digitViews").getType());
        assertEquals(TextView.class, declaredField(layer, "colonView").getType());
        assertEquals(TextView.class, declaredField(layer, "dateView").getType());
        assertEquals(TextView.class, declaredField(layer, "weatherView").getType());
        assertEquals(TextView.class, declaredMethod(layer, "createClockGlyph").getReturnType());
        assertEquals(TextView.class,
                declaredMethod(layer, "createInformationClone").getReturnType());

        for (Class<?> nested : layer.getDeclaredClasses()) {
            assertFalse("custom glyph renderer must not be compiled: " + nested.getName(),
                    "GlyphTextView".equals(nested.getSimpleName()));
            assertFalse("nested info renderer must not be compiled: " + nested.getName(),
                    "InfoRowView".equals(nested.getSimpleName()));
        }
    }

    private static Field declaredField(Class<?> owner, String name) {
        try {
            return owner.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            throw new AssertionError("missing transition field " + name, e);
        }
    }

    private static Method declaredMethod(Class<?> owner, String name) {
        for (Method method : owner.getDeclaredMethods()) {
            if (name.equals(method.getName())) {
                return method;
            }
        }
        throw new AssertionError("missing transition method " + name);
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
