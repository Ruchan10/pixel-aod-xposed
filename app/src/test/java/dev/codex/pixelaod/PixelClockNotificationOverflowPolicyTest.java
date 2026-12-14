package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockNotificationOverflowPolicyTest {
    @Test
    public void defaultPlusCountStyleShowsUpToFiveIconsWithPlusNumericCount() {
        for (int count = 0; count <= 5; count++) {
            PixelClockNotificationOverflowPolicy.Plan plan =
                    PixelClockNotificationOverflowPolicy.forCount(count);
            assertEquals(count, plan.visibleCount());
            assertEquals(0, plan.hiddenCount());
            assertFalse(plan.hasOverflow());
            assertEquals("", plan.overflowText());
            assertEquals(PixelClockNotificationOverflowPolicy.Style.PLUS_COUNT, plan.style());
        }

        PixelClockNotificationOverflowPolicy.Plan six =
                PixelClockNotificationOverflowPolicy.forCount(6);
        assertEquals(5, six.visibleCount());
        assertEquals(1, six.hiddenCount());
        assertTrue(six.hasOverflow());
        assertEquals("+1", six.overflowText());

        PixelClockNotificationOverflowPolicy.Plan twelve =
                PixelClockNotificationOverflowPolicy.forCount(12);
        assertEquals(5, twelve.visibleCount());
        assertEquals(7, twelve.hiddenCount());
        assertTrue(twelve.hasOverflow());
        assertEquals("+7", twelve.overflowText());
    }

    @Test
    public void dotStyleCapsVisibleIconsAtThreeWithSingleOverflowBullet() {
        for (int count = 0; count <= 3; count++) {
            PixelClockNotificationOverflowPolicy.Plan plan =
                    PixelClockNotificationOverflowPolicy.forCount(
                            count, PixelClockNotificationOverflowPolicy.Style.DOT);
            assertEquals(count, plan.visibleCount());
            assertEquals(0, plan.hiddenCount());
            assertFalse(plan.hasOverflow());
            assertEquals("", plan.overflowText());
        }

        PixelClockNotificationOverflowPolicy.Plan four =
                PixelClockNotificationOverflowPolicy.forCount(
                        4, PixelClockNotificationOverflowPolicy.Style.DOT);
        assertEquals(3, four.visibleCount());
        assertEquals(1, four.hiddenCount());
        assertTrue(four.hasOverflow());
        assertEquals("\u2022", four.overflowText());

        PixelClockNotificationOverflowPolicy.Plan twelve =
                PixelClockNotificationOverflowPolicy.forCount(
                        12, PixelClockNotificationOverflowPolicy.Style.DOT);
        assertEquals(3, twelve.visibleCount());
        assertEquals(9, twelve.hiddenCount());
        assertTrue(twelve.hasOverflow());
        assertEquals("\u2022", twelve.overflowText());
    }

    @Test
    public void styleParsingDefaultsToPlusCountAndRecognizesDot() {
        assertEquals(PixelClockNotificationOverflowPolicy.Style.PLUS_COUNT,
                PixelClockNotificationOverflowPolicy.Style.fromSetting(null));
        assertEquals(PixelClockNotificationOverflowPolicy.Style.PLUS_COUNT,
                PixelClockNotificationOverflowPolicy.Style.fromSetting(""));
        assertEquals(PixelClockNotificationOverflowPolicy.Style.PLUS_COUNT,
                PixelClockNotificationOverflowPolicy.Style.fromSetting(
                        PixelAodSettingsSchema.NOTIFICATION_OVERFLOW_STYLE_PLUS_COUNT));
        assertEquals(PixelClockNotificationOverflowPolicy.Style.DOT,
                PixelClockNotificationOverflowPolicy.Style.fromSetting(
                        PixelAodSettingsSchema.NOTIFICATION_OVERFLOW_STYLE_DOT));
    }
}
