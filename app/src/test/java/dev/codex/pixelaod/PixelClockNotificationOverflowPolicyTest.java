package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockNotificationOverflowPolicyTest {
    @Test
    public void zeroToThreeIconsHaveNoOverflow() {
        for (int count = 0; count <= 3; count++) {
            PixelClockNotificationOverflowPolicy.Plan plan =
                    PixelClockNotificationOverflowPolicy.forCount(count);
            assertEquals(count, plan.visibleCount());
            assertEquals(0, plan.hiddenCount());
            assertFalse(plan.hasOverflow());
            assertEquals("", plan.overflowText());
        }
    }

    @Test
    public void fourIconsShowThreeAndSingleOverflowDot() {
        PixelClockNotificationOverflowPolicy.Plan plan =
                PixelClockNotificationOverflowPolicy.forCount(4);

        assertEquals(3, plan.visibleCount());
        assertEquals(1, plan.hiddenCount());
        assertTrue(plan.hasOverflow());
        assertEquals("\u2022", plan.overflowText());
    }

    @Test
    public void largerCountsCapVisibleIconsAtThreeAndKeepSingleBulletDot() {
        PixelClockNotificationOverflowPolicy.Plan plan =
                PixelClockNotificationOverflowPolicy.forCount(12);

        assertEquals(3, plan.visibleCount());
        assertEquals(9, plan.hiddenCount());
        assertTrue(plan.hasOverflow());
        assertEquals("\u2022", plan.overflowText());
    }
}
