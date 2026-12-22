package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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

    @Test
    public void blocksPaddingRaiseWhenPrimaryLockscreenRemainsLarge() {
        assertFalse(LockscreenStackPositionController.resolveEffectiveCompactActive(
                true, false, true));
        assertTrue(LockscreenStackPositionController.resolveEffectiveCompactActive(
                true, true, false));
        assertTrue(LockscreenStackPositionController.resolveEffectiveCompactActive(
                true, false, false));
        assertFalse(LockscreenStackPositionController.resolveEffectiveCompactActive(
                false, false, false));
    }

    @Test
    public void recognizesOnlyNotificationRowsAndExcludesShelfAndFooter() {
        assertTrue(LockscreenStackPositionController.isNotificationRowClassName(
                "ExpandableNotificationRow"));
        assertTrue(LockscreenStackPositionController.isNotificationRowClassName(
                "OplusExpandableNotificationRow"));
        assertFalse(LockscreenStackPositionController.isNotificationRowClassName(
                "NotificationShelf"));
        assertFalse(LockscreenStackPositionController.isNotificationRowClassName(
                "FooterView"));
        assertFalse(LockscreenStackPositionController.isNotificationRowClassName(null));
    }

    @Test
    public void fluidCloudCardCutoffExcludesBottomCollapsedCapsule() {
        // Expanded Fluid Cloud card (~55% height on 3216px screen) counts.
        assertTrue(OplusFluidCapsuleLiveUpdateAdapter.isExpandedFluidCloudCardBounds(
                1789, 1300, 420, 3216, 4.0f));
        // Collapsed bottom Torch capsule (~84% height on 3168px screen) must NOT count.
        assertFalse(OplusFluidCapsuleLiveUpdateAdapter.isExpandedFluidCloudCardBounds(
                2650, 900, 240, 3168, 4.0f));
    }
}