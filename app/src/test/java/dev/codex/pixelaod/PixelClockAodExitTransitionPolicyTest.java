package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockAodExitTransitionPolicyTest {
    @Test
    public void renderDrivenInteractiveTransientHideRetargetsValidLockscreenScene() {
        assertEquals(PixelClockAodExitTransitionPolicy.Decision.PRESENT_LOCKSCREEN,
                PixelClockAodExitTransitionPolicy.decide(
                        true,
                        true,
                        true,
                        PixelClockPluginPresentationMapper.Action.HIDE,
                        PixelClockPresentationModel.Scene.SMALL));
    }

    @Test
    public void alreadyNonDozingPresentationKeepsNormalHide() {
        assertEquals(PixelClockAodExitTransitionPolicy.Decision.NORMAL,
                PixelClockAodExitTransitionPolicy.decide(
                        true,
                        false,
                        true,
                        PixelClockPluginPresentationMapper.Action.HIDE,
                        PixelClockPresentationModel.Scene.SMALL));
    }

    @Test
    public void loadOrRefreshDoesNotOverrideTransientHide() {
        assertEquals(PixelClockAodExitTransitionPolicy.Decision.NORMAL,
                PixelClockAodExitTransitionPolicy.decide(
                        false,
                        true,
                        true,
                        PixelClockPluginPresentationMapper.Action.HIDE,
                        PixelClockPresentationModel.Scene.SMALL));
    }

    @Test
    public void nonInteractiveDozingStateDoesNotOverrideTransientHide() {
        assertEquals(PixelClockAodExitTransitionPolicy.Decision.NORMAL,
                PixelClockAodExitTransitionPolicy.decide(
                        true,
                        true,
                        false,
                        PixelClockPluginPresentationMapper.Action.HIDE,
                        PixelClockPresentationModel.Scene.SMALL));
    }

    @Test
    public void invalidLockscreenSceneDoesNotOverrideTransientHide() {
        assertEquals(PixelClockAodExitTransitionPolicy.Decision.NORMAL,
                PixelClockAodExitTransitionPolicy.decide(
                        true,
                        true,
                        true,
                        PixelClockPluginPresentationMapper.Action.HIDE,
                        null));
    }

    @Test
    public void nonHideActionDoesNotOverrideEvenWhenAllExitSignalsArePresent() {
        assertEquals(PixelClockAodExitTransitionPolicy.Decision.NORMAL,
                PixelClockAodExitTransitionPolicy.decide(
                        true,
                        true,
                        true,
                        PixelClockPluginPresentationMapper.Action.PRESENT,
                        PixelClockPresentationModel.Scene.LARGE));
    }

    @Test
    public void renderDrivenAnimationRequiresRawUiStateAnimation() {
        assertTrue(PixelClockAodExitTransitionPolicy.animationAllowed(true, true));
        assertFalse(PixelClockAodExitTransitionPolicy.animationAllowed(true, false));
        assertFalse(PixelClockAodExitTransitionPolicy.animationAllowed(false, true));
    }
    @Test
    public void finishedDozingToLockscreenRequestsStaleHostRepair() {
        NativeKeyguardSceneEligibility gate = new NativeKeyguardSceneEligibility();

        assertTrue(PixelClockAodExitTransitionPolicy.shouldRepairFinishedNativeExit(
                gate.observe("DOZING", "LOCKSCREEN", 1.0f, "FINISHED",
                        "owner", "doze-finish")));
        assertTrue(PixelClockAodExitTransitionPolicy.shouldRepairFinishedNativeExit(
                gate.observe("AOD", "LOCKSCREEN", 1.0f, "FINISHED",
                        "owner", "aod-finish")));
    }

    @Test
    public void nativeExitRepairNeverStealsRunningAnimationOrOtherReturns() {
        NativeKeyguardSceneEligibility gate = new NativeKeyguardSceneEligibility();

        assertFalse(PixelClockAodExitTransitionPolicy.shouldRepairFinishedNativeExit(
                gate.observe("DOZING", "LOCKSCREEN", 0.0f, "STARTED",
                        "owner", "start")));
        assertFalse(PixelClockAodExitTransitionPolicy.shouldRepairFinishedNativeExit(
                gate.observe("DOZING", "LOCKSCREEN", 0.7f, "RUNNING",
                        "owner", "running")));
        assertFalse(PixelClockAodExitTransitionPolicy.shouldRepairFinishedNativeExit(
                gate.observe("DOZING", "LOCKSCREEN", 0.7f, "CANCELED",
                        "owner", "cancel")));
        assertFalse(PixelClockAodExitTransitionPolicy.shouldRepairFinishedNativeExit(
                gate.observe("OCCLUDED", "LOCKSCREEN", 1.0f, "FINISHED",
                        "owner", "alarm-return")));
    }

    @Test
    public void staleHostRepairIncludesAnIncompleteAodExitAnimation() {
        assertTrue(PixelClockAodExitTransitionPolicy.shouldRepairStaleHost(true, false));
        assertTrue(PixelClockAodExitTransitionPolicy.shouldRepairStaleHost(false, true));
        assertFalse(PixelClockAodExitTransitionPolicy.shouldRepairStaleHost(false, false));
    }

}
