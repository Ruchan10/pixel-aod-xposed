package dev.codex.pixelaod;

import org.junit.Test;
import java.util.Locale;
import java.util.TimeZone;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PixelClockTimeTickPolicyTest {
    @Test
    public void acceptsClockAndDisplayLifecycleActions() {
        assertTrue(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.TIME_TICK"));
        assertTrue(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.TIME_SET"));
        assertTrue(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.TIMEZONE_CHANGED"));
        assertTrue(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.LOCALE_CHANGED"));
        assertTrue(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.SCREEN_ON"));
        assertTrue(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.SCREEN_OFF"));
        assertFalse(PixelClockTimeTickPolicy.acceptsAction("android.intent.action.BATTERY_CHANGED"));
    }

    @Test
    public void refreshesOnlyWhenMinuteChanges() {
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(Long.MIN_VALUE, 123L));
        assertFalse(PixelClockTimeTickPolicy.shouldRefresh(123L, 123L));
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(123L, 124L));
    }

    private static PixelClockTimeTickPolicy.ClockState state(long millis, String zone,
            Locale locale, boolean is24Hour) {
        return new PixelClockTimeTickPolicy.ClockState(
                millis, TimeZone.getTimeZone(zone), locale, is24Hour);
    }

    @Test public void firstTickAndMissedMinutesRefresh() {
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(null,
                state(60_000L, "UTC", Locale.US, true)));
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(
                state(60_000L, "UTC", Locale.US, true),
                state(600_000L, "UTC", Locale.US, true)));
    }

    @Test public void duplicateVendorAndBroadcastTicksAreCoalesced() {
        assertFalse(PixelClockTimeTickPolicy.shouldRefresh(
                state(60_001L, "UTC", Locale.US, true),
                state(119_999L, "UTC", Locale.US, true)));
    }

    @Test public void wallClockMovingBackwardsRefreshes() {
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(
                state(600_000L, "UTC", Locale.US, true),
                state(60_000L, "UTC", Locale.US, true)));
    }

    @Test public void timezoneChangeInSameMinuteRefreshes() {
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(
                state(60_000L, "UTC", Locale.US, true),
                state(60_000L, "Asia/Singapore", Locale.US, true)));
    }

    @Test public void changedOffsetWithSameTimezoneIdRefreshes() {
        TimeZone zone = TimeZone.getTimeZone("UTC");
        PixelClockTimeTickPolicy.ClockState before =
                new PixelClockTimeTickPolicy.ClockState(60_000L, zone, Locale.US, true);
        zone.setRawOffset(3_600_000);
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(before,
                new PixelClockTimeTickPolicy.ClockState(60_000L, zone, Locale.US, true)));
    }

    @Test public void localeChangeInSameMinuteRefreshes() {
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(
                state(60_000L, "UTC", Locale.US, true),
                state(60_000L, "UTC", Locale.forLanguageTag("ar-EG"), true)));
    }

    @Test public void hourFormatChangeInSameMinuteRefreshes() {
        assertTrue(PixelClockTimeTickPolicy.shouldRefresh(
                state(60_000L, "UTC", Locale.US, true),
                state(60_000L, "UTC", Locale.US, false)));
    }

    @Test public void broadcastInvalidationDoesNotDefeatMinuteDeduplication() {
        assertFalse(PixelClockTimeTickPolicy.invalidatesClockFormat("android.intent.action.TIME_TICK"));
        assertFalse(PixelClockTimeTickPolicy.invalidatesClockFormat("android.intent.action.SCREEN_ON"));
        assertTrue(PixelClockTimeTickPolicy.invalidatesClockFormat("android.intent.action.TIME_SET"));
        assertTrue(PixelClockTimeTickPolicy.invalidatesClockFormat("android.intent.action.TIMEZONE_CHANGED"));
        assertTrue(PixelClockTimeTickPolicy.invalidatesClockFormat("android.intent.action.LOCALE_CHANGED"));
        assertFalse(PixelClockTimeTickPolicy.acceptsAction(null));
    }
}
