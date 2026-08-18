package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockWakefulnessRoutingPolicyTest {
    @Test
    public void onlyProcessGlobalWakeEventArmsPixelAodExit() {
        assertTrue(PixelClockWakefulnessRoutingPolicy.shouldArmAodExit(
                "dispatchStartedWakingUp"));
        assertFalse(PixelClockWakefulnessRoutingPolicy.shouldArmAodExit(
                "dispatchStartedGoingToSleep"));
        assertFalse(PixelClockWakefulnessRoutingPolicy.shouldArmAodExit(
                "onDreamingStopped"));
        assertFalse(PixelClockWakefulnessRoutingPolicy.shouldArmAodExit(
                "ACTION_SCREEN_ON"));
        assertFalse(PixelClockWakefulnessRoutingPolicy.shouldArmAodExit(null));
    }

    @Test
    public void armSourceIdentifiesTheGlobalWakefulnessCallback() {
        assertEquals(
                "WakefulnessLifecycle#dispatchStartedWakingUp",
                PixelClockWakefulnessRoutingPolicy.aodExitArmSource());
    }
}
