package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class PixelClockAodExitContinuityPolicyTest {
    @Test
    public void pendingDozeExitKeepsReplacementOwnerDuringTransientHide() {
        assertEquals(PixelClockAodExitContinuityPolicy.Decision.KEEP_REPLACEMENT,
                PixelClockAodExitContinuityPolicy.decide(
                        true,
                        true,
                        PixelClockPluginPresentationMapper.Action.HIDE));
    }

    @Test
    public void lockscreenPresentationCompletesPendingDozeExit() {
        assertTrue(PixelClockAodExitContinuityPolicy.completesHandoff(
                true,
                false,
                PixelClockPluginPresentationMapper.Action.PRESENT));
    }

    @Test
    public void ordinaryUnlockStillHidesReplacement() {
        assertEquals(PixelClockAodExitContinuityPolicy.Decision.HIDE_REPLACEMENT,
                PixelClockAodExitContinuityPolicy.decide(
                        false,
                        false,
                        PixelClockPluginPresentationMapper.Action.HIDE));
    }

    @Test
    public void unarmedDozingHideCannotCreateAReplacementHold() {
        assertEquals(PixelClockAodExitContinuityPolicy.Decision.HIDE_REPLACEMENT,
                PixelClockAodExitContinuityPolicy.decide(
                        false,
                        true,
                        PixelClockPluginPresentationMapper.Action.HIDE));
    }
}
