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
    public void recognizesNotificationFluidCloudAndMediaRowsAndExcludesShelfAndFooter() {
        assertTrue(LockscreenStackPositionController.isNotificationRowClassName(
                "ExpandableNotificationRow"));
        assertTrue(LockscreenStackPositionController.isNotificationRowClassName(
                "OplusExpandableNotificationRow"));
        assertTrue(LockscreenStackPositionController.isNotificationRowClassName(
                "OplusCustomRow"));
        assertTrue(LockscreenStackPositionController.isNotificationRowClassName(
                "MediaContainerView"));
        assertFalse(LockscreenStackPositionController.isNotificationRowClassName(
                "NotificationShelf"));
        assertFalse(LockscreenStackPositionController.isNotificationRowClassName(
                "FooterView"));
        assertFalse(LockscreenStackPositionController.isNotificationRowClassName(null));
    }

    @Test
    public void disablesSuppressSmallSizeDeliverWhenPixelLockscreenClockEnabled() {
        assertFalse(LockscreenStackPositionController.resolveSuppressSmallSizeDeliver(true, true));
        assertFalse(LockscreenStackPositionController.resolveSuppressSmallSizeDeliver(true, false));
        assertTrue(LockscreenStackPositionController.resolveSuppressSmallSizeDeliver(false, true));
        assertFalse(LockscreenStackPositionController.resolveSuppressSmallSizeDeliver(false, false));
        assertFalse(LockscreenStackPositionController.shouldUseFallbackContentOverride(true, true));
        assertTrue(LockscreenStackPositionController.shouldUseFallbackContentOverride(false, true));
        assertFalse(LockscreenStackPositionController.shouldUseFallbackContentOverride(false, false));
    }
}