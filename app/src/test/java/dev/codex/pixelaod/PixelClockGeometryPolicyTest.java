package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockGeometryPolicyTest {
    private static final float EPSILON = 0f;

    @Test
    public void lockscreenLargeTargetMatchesDesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.LS_LARGE);

        assertEquals(.47f, target.baseWidthRatio, EPSILON);
        assertEquals(.215f, target.topRatio, EPSILON);
        assertEquals(-10f, target.topDp, EPSILON);
        assertEquals(1.0f, target.scale, EPSILON);
        assertEquals(450f, target.weight, EPSILON);
        assertEquals(144f, target.opsz, EPSILON);
        assertEquals(-.07f, target.trackingFactor, EPSILON);
        assertFalse(target.burnInEnabled);
        assertSharedVariation(target);
    }

    @Test
    public void aodLargeTargetMatchesDesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.AOD_LARGE);

        assertEquals(.47f, target.baseWidthRatio, EPSILON);
        assertEquals(.215f, target.topRatio, EPSILON);
        assertEquals(-24f, target.topDp, EPSILON);
        assertEquals(.9f, target.scale, EPSILON);
        assertEquals(100f, target.weight, EPSILON);
        assertEquals(144f, target.opsz, EPSILON);
        assertEquals(-.06f, target.trackingFactor, EPSILON);
        assertTrue(target.burnInEnabled);
        assertSharedVariation(target);
    }

    @Test
    public void lockscreenSmallTargetMatchesDesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.LS_SMALL);

        assertEquals(.36170214f, target.scale, EPSILON);
        assertEquals(.25f, target.centerRatio, EPSILON);
        assertEquals(8f, target.centerDp, EPSILON);
        assertEquals(.105f, target.topRatio, EPSILON);
        assertEquals(25f, target.topDp, EPSILON);
        assertEquals(500f, target.weight, EPSILON);
        assertEquals(96f, target.opsz, EPSILON);
        assertEquals(-.09f, target.trackingFactor, EPSILON);
        assertFalse(target.burnInEnabled);
        assertSharedVariation(target);
    }

    @Test
    public void aodSmallTargetMatchesDesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.AOD_SMALL);

        assertEquals(.36170214f, target.scale, EPSILON);
        assertEquals(.25f, target.centerRatio, EPSILON);
        assertEquals(10f, target.centerDp, EPSILON);
        assertEquals(.105f, target.topRatio, EPSILON);
        assertEquals(9f, target.topDp, EPSILON);
        assertEquals(180f, target.weight, EPSILON);
        assertEquals(96f, target.opsz, EPSILON);
        assertEquals(-.09f, target.trackingFactor, EPSILON);
        assertTrue(target.burnInEnabled);
        assertSharedVariation(target);
    }

    @Test
    public void lockscreenImmersedTargetMatchesDesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.LS_IMMERSED);

        assertEquals(.32978722f, target.scale, EPSILON);
        assertEquals(.25f, target.centerRatio, EPSILON);
        assertEquals(8f, target.centerDp, EPSILON);
        assertEquals(.072f, target.topRatio, EPSILON);
        assertEquals(30f, target.topDp, EPSILON);
        assertEquals(500f, target.weight, EPSILON);
        assertEquals(96f, target.opsz, EPSILON);
        assertEquals(-.09f, target.trackingFactor, EPSILON);
        assertEquals(.155f, target.textRatio, EPSILON);
        assertEquals(.09f, target.infoYRatio, EPSILON);
        assertFalse(target.burnInEnabled);
        assertSharedVariation(target);
    }

    @Test
    public void informationContentAndBurnInConstantsMatchDesignLiterals() {
        assertEquals(.75f, PixelClockGeometryPolicy.INFO_CENTER_RATIO, EPSILON);
        assertEquals(-36f, PixelClockGeometryPolicy.LOCKSCREEN_INFO_X_DP, EPSILON);
        assertEquals(-34f, PixelClockGeometryPolicy.AOD_INFO_X_DP, EPSILON);
        assertEquals(.118f, PixelClockGeometryPolicy.INFO_Y_RATIO, EPSILON);
        assertEquals(33f, PixelClockGeometryPolicy.INFO_Y_OFFSET_DP, EPSILON);
        assertEquals(1f, PixelClockGeometryPolicy.DATE_WEATHER_GAP_DP, EPSILON);
        assertEquals(12f, PixelClockGeometryPolicy.COMPACT_CLOCK_INFO_MIN_GAP_DP, EPSILON);
        assertEquals(22f, PixelClockGeometryPolicy.WEATHER_ICON_SLOT_DP, EPSILON);
        assertEquals(2f, PixelClockGeometryPolicy.WEATHER_ICON_CONTENT_INSET_DP, EPSILON);
        assertEquals(4f, PixelClockGeometryPolicy.WEATHER_ICON_GAP_DP, EPSILON);
        assertEquals(.255f, PixelClockGeometryPolicy.PARTIAL_CONTENT_TOP_RATIO, EPSILON);
        assertEquals(32f, PixelClockGeometryPolicy.PARTIAL_CONTENT_X_DP, EPSILON);
        assertEquals(-16f, PixelClockGeometryPolicy.AOD_SMALL_VERTICAL_SHIFT_DP, EPSILON);
        assertEquals(32f, PixelClockGeometryPolicy.AOD_SMALL_PAINTED_LEADING_DP, EPSILON);
        assertEquals(28f, PixelClockGeometryPolicy.MEDIA_TO_NOTIFICATION_GAP_DP, EPSILON);
        assertEquals(18f, PixelClockGeometryPolicy.NOTIFICATION_ICON_SIZE_DP, EPSILON);
        assertEquals(15f, PixelClockGeometryPolicy.NOTIFICATION_ICON_GAP_DP, EPSILON);
        assertEquals(7, PixelClockGeometryPolicy.MAX_NOTIFICATION_ICONS);
        assertEquals(83, PixelClockGeometryPolicy.BURN_IN_X_PERIOD_MINUTES);
        assertEquals(521, PixelClockGeometryPolicy.BURN_IN_Y_PERIOD_MINUTES);
        assertEquals(.75f, PixelClockGeometryPolicy.BATTERY_BURN_IN_X_SCALE, EPSILON);
        assertEquals(.5f, PixelClockGeometryPolicy.BATTERY_BURN_IN_Y_SCALE, EPSILON);
        assertEquals(64f, PixelClockGeometryPolicy.BATTERY_BOTTOM_MARGIN_DP, EPSILON);
    }

    @Test
    public void compactAodMovesUpRelativeToTheLockscreenBaseline() {
        assertEquals(-16f, PixelClockGeometryPolicy.AOD_SMALL.topDp
                - PixelClockGeometryPolicy.LS_SMALL.topDp, EPSILON);
        assertTrue(PixelClockGeometryPolicy.AOD_SMALL.topDp
                < PixelClockGeometryPolicy.LS_SMALL.topDp);
    }

    @Test
    public void compactAodClockAlignmentLocksPaintedLeadingEdgeToContentColumnLtr() {
        float shift = PixelClockGeometryPolicy.resolveCompactAodClockAlignmentShift(
                1440f, 92f, 408f, 20f, 128f, false);

        assertEquals(16f, shift, EPSILON);
        assertEquals(128f, 92f + shift + 20f, EPSILON);
    }

    @Test
    public void compactAodClockAlignmentMirrorsTheContentColumnForRtl() {
        float shift = PixelClockGeometryPolicy.resolveCompactAodClockAlignmentShift(
                1440f, 982f, 1290f, 20f, 128f, true);

        assertEquals(42f, shift, EPSILON);
        assertEquals(128f, 1440f - (1290f + shift - 20f), EPSILON);
    }

    @Test
    public void compactInformationStartKeepsCenteredPositionWhenGapIsAlreadySafe() {
        assertEquals(760f, PixelClockGeometryPolicy.resolveCompactInformationStart(
                760f, 700f, 48f, 1200f), EPSILON);
    }

    @Test
    public void compactInformationStartMovesRightOnlyEnoughToProtectWideClock() {
        assertEquals(815f, PixelClockGeometryPolicy.resolveCompactInformationStart(
                760f, 767f, 48f, 1200f), EPSILON);
    }

    @Test
    public void compactInformationStartRespectsRightEdgeCapacity() {
        assertEquals(820f, PixelClockGeometryPolicy.resolveCompactInformationStart(
                760f, 810f, 48f, 820f), EPSILON);
    }

    private static PixelClockGeometryPolicy.SurfaceTarget target(
            PixelClockGeometryPolicy.Surface surface) {
        return PixelClockGeometryPolicy.target(surface);
    }

    private static void assertSharedVariation(PixelClockGeometryPolicy.SurfaceTarget target) {
        assertEquals(100f, target.wdth, EPSILON);
        assertEquals(100f, target.rond, EPSILON);
        assertEquals(0f, target.grad, EPSILON);
        assertEquals(0f, target.slnt, EPSILON);
    }
}
