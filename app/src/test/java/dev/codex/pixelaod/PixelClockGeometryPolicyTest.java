package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockGeometryPolicyTest {
    private static final float EPSILON = 0f;

    @Test
    public void lockscreenLargeTargetMatchesAndroid17DesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.LS_LARGE);

        assertEquals(.47f, target.baseWidthRatio, EPSILON);
        assertEquals(.255f, target.topRatio, EPSILON);
        assertEquals(0f, target.topDp, EPSILON);
        assertEquals(1.0f, target.scale, EPSILON);
        assertEquals(500f, target.weight, EPSILON);
        assertEquals(144f, target.opsz, EPSILON);
        assertEquals(0f, target.trackingFactor, EPSILON);
        assertFalse(target.burnInEnabled);
        assertSurfaceVariation(target, 100f);
    }

    @Test
    public void aodLargeTargetMatchesAndroid17InwardConvergenceLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.AOD_LARGE);

        assertEquals(.47f, target.baseWidthRatio, EPSILON);
        assertEquals(.255f, target.topRatio, EPSILON);
        assertEquals(0f, target.topDp, EPSILON);
        assertEquals(.86f, target.scale, EPSILON);
        assertEquals(200f, target.weight, EPSILON);
        assertEquals(144f, target.opsz, EPSILON);
        assertEquals(0f, target.trackingFactor, EPSILON);
        assertTrue(target.burnInEnabled);
        assertSurfaceVariation(target, 85f);
    }

    @Test
    public void lockscreenSmallTargetMatchesAndroid17DesignLiterals() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.LS_SMALL);

        assertEquals(.435f, target.scale, EPSILON);
        assertEquals(.285f, target.centerRatio, EPSILON);
        assertEquals(12f, target.centerDp, EPSILON);
        assertEquals(.060f, target.topRatio, EPSILON);
        assertEquals(17f, target.topDp, EPSILON);
        assertEquals(500f, target.weight, EPSILON);
        assertEquals(96f, target.opsz, EPSILON);
        assertEquals(-.09f, target.trackingFactor, EPSILON);
        assertFalse(target.burnInEnabled);
        assertSurfaceVariation(target, 100f);
    }

    @Test
    public void aodSmallTargetKeepsZeroVerticalJumpAndCondensesToWdth85() {
        PixelClockGeometryPolicy.SurfaceTarget target = target(
                PixelClockGeometryPolicy.Surface.AOD_SMALL);

        assertEquals(.435f, target.scale, EPSILON);
        assertEquals(.285f, target.centerRatio, EPSILON);
        assertEquals(10f, target.centerDp, EPSILON);
        assertEquals(.060f, target.topRatio, EPSILON);
        assertEquals(17f, target.topDp, EPSILON);
        assertEquals(200f, target.weight, EPSILON);
        assertEquals(96f, target.opsz, EPSILON);
        assertEquals(-.09f, target.trackingFactor, EPSILON);
        assertTrue(target.burnInEnabled);
        assertSurfaceVariation(target, 85f);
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
        assertSurfaceVariation(target, 100f);
    }

    @Test
    public void informationContentAndBurnInConstantsMatchAndroid17Literals() {
        assertEquals(.75f, PixelClockGeometryPolicy.INFO_CENTER_RATIO, EPSILON);
        assertEquals(-24f, PixelClockGeometryPolicy.LOCKSCREEN_INFO_X_DP, EPSILON);
        assertEquals(-22f, PixelClockGeometryPolicy.AOD_INFO_X_DP, EPSILON);
        assertEquals(.060f, PixelClockGeometryPolicy.INFO_Y_RATIO, EPSILON);
        assertEquals(41f, PixelClockGeometryPolicy.INFO_Y_OFFSET_DP, EPSILON);
        assertEquals(.130f, PixelClockGeometryPolicy.LOWER_INFO_Y_RATIO, EPSILON);
        assertEquals(50f, PixelClockGeometryPolicy.LOWER_INFO_Y_OFFSET_DP, EPSILON);
        assertEquals(4f, PixelClockGeometryPolicy.DATE_WEATHER_GAP_DP, EPSILON);
        assertEquals(10f, PixelClockGeometryPolicy.COMPACT_CLOCK_INFO_MIN_GAP_DP, EPSILON);
        assertEquals(20f, PixelClockGeometryPolicy.WEATHER_ICON_SLOT_DP, EPSILON);
        assertEquals(2f, PixelClockGeometryPolicy.WEATHER_ICON_CONTENT_INSET_DP, EPSILON);
        assertEquals(4f, PixelClockGeometryPolicy.WEATHER_ICON_GAP_DP, EPSILON);
        assertEquals(.242f, PixelClockGeometryPolicy.PARTIAL_CONTENT_TOP_RATIO, EPSILON);
        assertEquals(.222f, PixelClockGeometryPolicy.PARTIAL_MEDIA_TOP_RATIO, EPSILON);
        assertEquals(32f, PixelClockGeometryPolicy.PARTIAL_CONTENT_X_DP, EPSILON);
        assertEquals(56f, PixelClockGeometryPolicy.SMALL_CONTENT_TOP_GAP_DP, EPSILON);
        assertEquals(27f, PixelClockGeometryPolicy.LOCKSCREEN_NOTIFICATION_STACK_BASE_GAP_DP, EPSILON);
        assertEquals(0f, PixelClockGeometryPolicy.AOD_SMALL_VERTICAL_SHIFT_DP, EPSILON);
        assertEquals(32f, PixelClockGeometryPolicy.AOD_SMALL_PAINTED_LEADING_DP, EPSILON);
        assertEquals(48f, PixelClockGeometryPolicy.MEDIA_TO_NOTIFICATION_GAP_DP, EPSILON);
        assertEquals(16.5f, PixelClockGeometryPolicy.NOTIFICATION_ICON_SIZE_DP, EPSILON);
        assertEquals(10f, PixelClockGeometryPolicy.NOTIFICATION_ICON_GAP_DP, EPSILON);
        assertEquals(10f, PixelClockGeometryPolicy.NOTIFICATION_OVERFLOW_GAP_DP, EPSILON);
        assertEquals(4f, PixelClockGeometryPolicy.NOTIFICATION_OVERFLOW_DOT_SIZE_DP, EPSILON);
        assertEquals(5, PixelClockGeometryPolicy.MAX_NOTIFICATION_ICONS);
        assertEquals(83, PixelClockGeometryPolicy.BURN_IN_X_PERIOD_MINUTES);
        assertEquals(521, PixelClockGeometryPolicy.BURN_IN_Y_PERIOD_MINUTES);
        assertEquals(.75f, PixelClockGeometryPolicy.BATTERY_BURN_IN_X_SCALE, EPSILON);
        assertEquals(.5f, PixelClockGeometryPolicy.BATTERY_BURN_IN_Y_SCALE, EPSILON);
        assertEquals(32f, PixelClockGeometryPolicy.BATTERY_BOTTOM_MARGIN_DP, EPSILON);
    }

    @Test
    public void compactAodHoldsLockscreenVerticalBaselineWithoutUpwardJump() {
        assertEquals(0f, PixelClockGeometryPolicy.AOD_SMALL.topDp
                - PixelClockGeometryPolicy.LS_SMALL.topDp, EPSILON);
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

    @Test
    public void classicTargetsRestoreBf436bcGeometryAndWdth100() {
        PixelClockGeometryPolicy.SurfaceTarget lsLarge = PixelClockGeometryPolicy.target(
                PixelClockGeometryPolicy.Surface.LS_LARGE, true);
        assertEquals(.47f, lsLarge.baseWidthRatio, EPSILON);
        assertEquals(.215f, lsLarge.topRatio, EPSILON);
        assertEquals(-10f, lsLarge.topDp, EPSILON);
        assertEquals(1.0f, lsLarge.scale, EPSILON);
        assertEquals(450f, lsLarge.weight, EPSILON);
        assertEquals(-.07f, lsLarge.trackingFactor, EPSILON);
        assertSurfaceVariation(lsLarge, 100f);

        PixelClockGeometryPolicy.SurfaceTarget aodLarge = PixelClockGeometryPolicy.target(
                PixelClockGeometryPolicy.Surface.AOD_LARGE, true);
        assertEquals(.47f, aodLarge.baseWidthRatio, EPSILON);
        assertEquals(.215f, aodLarge.topRatio, EPSILON);
        assertEquals(-24f, aodLarge.topDp, EPSILON);
        assertEquals(.9f, aodLarge.scale, EPSILON);
        assertEquals(100f, aodLarge.weight, EPSILON);
        assertEquals(-.06f, aodLarge.trackingFactor, EPSILON);
        assertTrue(aodLarge.burnInEnabled);
        assertSurfaceVariation(aodLarge, 100f);

        PixelClockGeometryPolicy.SurfaceTarget lsSmall = PixelClockGeometryPolicy.target(
                PixelClockGeometryPolicy.Surface.LS_SMALL, true);
        assertEquals(.395f, lsSmall.scale, EPSILON);
        assertEquals(.130f, lsSmall.topRatio, EPSILON);
        assertEquals(26f, lsSmall.topDp, EPSILON);
        assertEquals(500f, lsSmall.weight, EPSILON);
        assertSurfaceVariation(lsSmall, 100f);

        PixelClockGeometryPolicy.SurfaceTarget aodSmall = PixelClockGeometryPolicy.target(
                PixelClockGeometryPolicy.Surface.AOD_SMALL, true);
        assertEquals(.395f, aodSmall.scale, EPSILON);
        assertEquals(.130f, aodSmall.topRatio, EPSILON);
        assertEquals(10f, aodSmall.topDp, EPSILON);
        assertEquals(180f, aodSmall.weight, EPSILON);
        assertEquals(-16f, PixelClockGeometryPolicy.CLASSIC_AOD_SMALL_VERTICAL_SHIFT_DP, EPSILON);
        assertSurfaceVariation(aodSmall, 100f);

        assertEquals(.435f, PixelClockGeometryPolicy.LS_SMALL_LOWER.scale, EPSILON);
        assertEquals(.435f, PixelClockGeometryPolicy.AOD_SMALL_LOWER.scale, EPSILON);
        assertEquals(PixelClockGeometryPolicy.LS_IMMERSED,
                PixelClockGeometryPolicy.target(PixelClockGeometryPolicy.Surface.LS_IMMERSED, true));
    }

    private static PixelClockGeometryPolicy.SurfaceTarget target(
            PixelClockGeometryPolicy.Surface surface) {
        return PixelClockGeometryPolicy.target(surface);
    }

    private static void assertSurfaceVariation(
            PixelClockGeometryPolicy.SurfaceTarget target, float expectedWdth) {
        assertEquals(expectedWdth, target.wdth, EPSILON);
        assertEquals(100f, target.rond, EPSILON);
        assertEquals(0f, target.grad, EPSILON);
        assertEquals(0f, target.slnt, EPSILON);
    }
}
