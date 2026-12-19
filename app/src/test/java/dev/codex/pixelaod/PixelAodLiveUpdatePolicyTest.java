package dev.codex.pixelaod;

import android.app.Notification;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelAodLiveUpdatePolicyTest {
    @Test
    public void detectsPromotedSignalsFromFlagsChipTemplateAndSegments() {
        assertTrue(PixelAodLiveUpdatePolicy.FLAG_PROMOTED_ONGOING != 0);
        assertTrue(PixelAodLiveUpdatePolicy.isPromotedSignal(
                PixelAodLiveUpdatePolicy.FLAG_PROMOTED_ONGOING, "", null, false));
        assertTrue(PixelAodLiveUpdatePolicy.isPromotedSignal(
                0, true, "", null, false));
        assertTrue(PixelAodLiveUpdatePolicy.isPromotedSignal(
                0, "5 min", null, false));
        assertTrue(PixelAodLiveUpdatePolicy.isPromotedSignal(
                0, "", "android.app.Notification$ProgressStyle", false));
        assertTrue(PixelAodLiveUpdatePolicy.isPromotedSignal(
                0, "", null, true));
        assertFalse(PixelAodLiveUpdatePolicy.isPromotedSignal(
                Notification.FLAG_ONGOING_EVENT, false, "",
                "android.app.Notification$BigTextStyle", false));
    }

    @Test
    public void priorityOrderPrefersPromotedProgressOverGenericLiveActivities() {
        int promotedProgress = PixelAodLiveUpdatePolicy.classifyPriority(
                true, true, null, false, false, false, false, false);
        int promotedGeneric = PixelAodLiveUpdatePolicy.classifyPriority(
                true, false, null, false, false, false, false, false);
        int navigation = PixelAodLiveUpdatePolicy.classifyPriority(
                false, false, Notification.CATEGORY_NAVIGATION, false, false, true, false, false);
        int call = PixelAodLiveUpdatePolicy.classifyPriority(
                false, false, Notification.CATEGORY_CALL, false, false, false, true, false);
        int timer = PixelAodLiveUpdatePolicy.classifyPriority(
                false, false, "stopwatch", false, true, false, false, true);
        int oosCarrier = PixelAodLiveUpdatePolicy.classifyPriority(
                false, false, null, true, false, false, false, false);

        assertTrue(promotedProgress > promotedGeneric);
        assertTrue(promotedGeneric > navigation);
        assertTrue(navigation > call);
        assertTrue(call > timer);
        assertTrue(timer > oosCarrier);
        assertTrue(oosCarrier > PixelAodLiveUpdatePolicy.PRIORITY_NONE);
    }

    @Test
    public void selectBestRespectsPriorityPostTimeAndEnabledFlag() {
        PixelAodLiveUpdatePolicy.LiveUpdateData nav = new PixelAodLiveUpdatePolicy.LiveUpdateData(
                "k1", "com.maps", "Turn left", "300 m", "4 min", 0, 0, false,
                0xFF4285F4, false, PixelAodLiveUpdatePolicy.PRIORITY_LIVE_NAVIGATION, 100L, null);
        PixelAodLiveUpdatePolicy.LiveUpdateData delivery = new PixelAodLiveUpdatePolicy.LiveUpdateData(
                "k2", "com.delivery", "Driver arriving", "2 stops away", "2 min", 75, 100, false,
                0xFF34A853, true, PixelAodLiveUpdatePolicy.PRIORITY_PROMOTED_PROGRESS, 90L, null);

        PixelAodLiveUpdatePolicy.LiveUpdateData winner =
                PixelAodLiveUpdatePolicy.selectBest(Arrays.asList(nav, delivery), true);
        assertEquals("k2", winner.notificationKey);
        assertEquals(0.75f, PixelAodLiveUpdatePolicy.progressFraction(winner), 0.001f);
        assertEquals(-1f, PixelAodLiveUpdatePolicy.progressFraction(nav), 0.001f);

        assertFalse(PixelAodLiveUpdatePolicy.selectBest(
                Collections.singletonList(delivery), false).hasDisplayableText());
    }

    @Test
    public void sameSemanticDataDetectsChanges() {
        PixelAodLiveUpdatePolicy.LiveUpdateData a = new PixelAodLiveUpdatePolicy.LiveUpdateData(
                "k1", "pkg", "Title", "Sub", "3 min", 30, 100, false,
                0xFF112233, true, PixelAodLiveUpdatePolicy.PRIORITY_PROMOTED_PROGRESS, 100L, null);
        PixelAodLiveUpdatePolicy.LiveUpdateData b = new PixelAodLiveUpdatePolicy.LiveUpdateData(
                "k1", "pkg", "Title", "Sub", "3 min", 30, 100, false,
                0xFF112233, true, PixelAodLiveUpdatePolicy.PRIORITY_PROMOTED_PROGRESS, 200L, null);
        PixelAodLiveUpdatePolicy.LiveUpdateData c = new PixelAodLiveUpdatePolicy.LiveUpdateData(
                "k1", "pkg", "Title", "Sub", "2 min", 50, 100, false,
                0xFF112233, true, PixelAodLiveUpdatePolicy.PRIORITY_PROMOTED_PROGRESS, 200L, null);

        assertTrue(PixelAodLiveUpdatePolicy.sameSemanticData(a, b));
        assertFalse(PixelAodLiveUpdatePolicy.sameSemanticData(a, c));
    }

    @Test
    public void acceptsNoClearTimerWithChronometerWithoutFluidCarrier() {
        assertTrue(PixelAodLiveUpdatePolicy.isEligibleLiveActivityFlags(
                false, Notification.FLAG_NO_CLEAR));
        assertFalse(PixelAodLiveUpdatePolicy.isEligibleLiveActivityFlags(false, 0));
        assertTrue(PixelAodLiveUpdatePolicy.isTimerOrStopwatchChannel(
                "timer_notification_channel2"));
        assertFalse(PixelAodLiveUpdatePolicy.isTimerOrStopwatchChannel("alarm_upcoming"));
        assertEquals(PixelAodLiveUpdatePolicy.PRIORITY_LIVE_TIMER_OR_RECORDING,
                PixelAodLiveUpdatePolicy.classifyPriority(
                        false, false, null, false, true, false, false, false));
    }

    @Test
    public void formatsAodSafeMinuteGranularityCountdownChip() {
        assertEquals("", PixelAodLiveUpdatePolicy.formatCountdownChip(0L));
        assertEquals("<1m", PixelAodLiveUpdatePolicy.formatCountdownChip(45000L));
        assertEquals("1m", PixelAodLiveUpdatePolicy.formatCountdownChip(60000L));
        assertEquals("10m", PixelAodLiveUpdatePolicy.formatCountdownChip(597000L));
        assertEquals("1h 5m", PixelAodLiveUpdatePolicy.formatCountdownChip(3900000L));
        assertEquals("2h", PixelAodLiveUpdatePolicy.formatCountdownChip(7200000L));
    }

    @Test
    public void resolvesChronometerChipFromNotificationWhenAndOplusCapsuleJson() {
        long nowWall = 1_700_000_000_000L;
        long nowElapsed = 500_000L;
        assertEquals("5m", PixelAodLiveUpdatePolicy.resolveChronometerChip(
                true, true, nowWall + 295_000L, 0L, nowWall, nowElapsed));
        assertEquals("3m", PixelAodLiveUpdatePolicy.resolveChronometerChip(
                true, false, nowWall - 190_000L, 0L, nowWall, nowElapsed));
        assertEquals("2m", PixelAodLiveUpdatePolicy.resolveChronometerChip(
                true, true, 0L, nowElapsed + 110_000L, nowWall, nowElapsed));
        String capsuleJson = "{" + '"' + "countDown" + '"' + ":true,"
                + '"' + "when" + '"' + ":" + (nowWall + 185_000L) + "}";
        assertEquals("4m", PixelAodLiveUpdatePolicy.extractOplusCapsuleChip(capsuleJson, nowWall));
    }
}
