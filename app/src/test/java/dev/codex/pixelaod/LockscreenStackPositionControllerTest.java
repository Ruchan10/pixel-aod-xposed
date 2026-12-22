package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class LockscreenStackPositionControllerTest {
    @Test
    public void raisesStockOplusLockscreenPaddingToCompactClockBottomPlusGap() {
        assertEquals(574, LockscreenStackPositionController.resolveStackScrollerPaddingPx(
                true, true, true, 893, 574, 224));
    }

    @Test
    public void neverPushesExpandedOrUnlockedShadeDownward() {
        assertEquals(280, LockscreenStackPositionController.resolveStackScrollerPaddingPx(
                true, true, true, 280, 574, 224));
    }

    @Test
    public void respectsMinimumSafeStatusBarFloor() {
        assertEquals(224, LockscreenStackPositionController.resolveStackScrollerPaddingPx(
                true, true, true, 893, 120, 224));
    }

    @Test
    public void preservesStockPaddingWhenRaiseToggleDisabledOrLargeSceneActive() {
        assertEquals(893, LockscreenStackPositionController.resolveStackScrollerPaddingPx(
                true, false, true, 893, 574, 224));
        assertEquals(893, LockscreenStackPositionController.resolveStackScrollerPaddingPx(
                true, true, false, 893, 574, 224));
        assertEquals(893, LockscreenStackPositionController.resolveStackScrollerPaddingPx(
                false, true, true, 893, 574, 224));
    }

    @Test
    public void addsReclaimedTopPaddingToMaxVerticalNotificationSpace() {
        assertEquals(1719f, LockscreenStackPositionController.resolveAdjustedMaxVerticalSpacePx(
                1400f, 319), 0.001f);
        assertEquals(1400f, LockscreenStackPositionController.resolveAdjustedMaxVerticalSpacePx(
                1400f, 0), 0.001f);
    }
}