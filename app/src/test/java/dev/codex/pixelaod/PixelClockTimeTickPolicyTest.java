package dev.codex.pixelaod;

import org.junit.Test;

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
}
