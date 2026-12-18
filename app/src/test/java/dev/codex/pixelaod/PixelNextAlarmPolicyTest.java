package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public final class PixelNextAlarmPolicyTest {
    @Test
    public void displayWindowMatchesAospTwelveHourThreshold() {
        long now = 1_700_000_000_000L;
        assertFalse(PixelNextAlarmPolicy.isWithinDisplayWindow(now - 1L, now));
        assertFalse(PixelNextAlarmPolicy.isWithinDisplayWindow(now, now));
        assertTrue(PixelNextAlarmPolicy.isWithinDisplayWindow(now + 60_000L, now));
        assertTrue(PixelNextAlarmPolicy.isWithinDisplayWindow(
                now + PixelNextAlarmPolicy.ALARM_VISIBILITY_WINDOW_MILLIS, now));
        assertFalse(PixelNextAlarmPolicy.isWithinDisplayWindow(
                now + PixelNextAlarmPolicy.ALARM_VISIBILITY_WINDOW_MILLIS + 1L, now));
    }

    @Test
    public void formatsNextAlarmIn24HourAnd12HourModes() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        Calendar cal = Calendar.getInstance(utc);
        cal.set(2026, Calendar.DECEMBER, 17, 7, 30, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long morning = cal.getTimeInMillis();

        assertEquals("07:30",
                PixelNextAlarmPolicy.formatAlarmTime(morning, true, Locale.ENGLISH, utc));
        assertEquals("7:30 AM",
                PixelNextAlarmPolicy.formatAlarmTime(morning, false, Locale.ENGLISH, utc));
        assertEquals("",
                PixelNextAlarmPolicy.formatAlarmTime(0L, true, Locale.ENGLISH, utc));
    }

    @Test
    public void exportsExpectedIconGeometryConstants() {
        assertEquals(16f, PixelNextAlarmPolicy.ICON_SIZE_DP, 0f);
        assertEquals(4f, PixelNextAlarmPolicy.ICON_END_GAP_DP, 0f);
        assertEquals(10f, PixelNextAlarmPolicy.GROUP_START_GAP_DP, 0f);
    }
}
