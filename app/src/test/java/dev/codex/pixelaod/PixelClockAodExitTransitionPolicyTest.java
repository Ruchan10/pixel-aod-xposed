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
}
