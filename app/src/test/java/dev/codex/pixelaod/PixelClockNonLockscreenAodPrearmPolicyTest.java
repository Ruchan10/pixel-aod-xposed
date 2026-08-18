package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockNonLockscreenAodPrearmPolicyTest {
    @Test
    public void binderPrearmMakesWakefulnessFallbackIdempotent() {
        assertTrue(PixelClockNonLockscreenAodPrearmPolicy.shouldPrepare(false));
        assertFalse(PixelClockNonLockscreenAodPrearmPolicy.shouldPrepare(true));
    }

    @Test
    public void prearmedUnlockedRenderCannotMoveTheFirstFrame() {
        assertEquals(PixelClockNonLockscreenAodPrearmPolicy.Decision.HOLD_INTERMEDIATE,
                PixelClockNonLockscreenAodPrearmPolicy.route(
                        true, PixelClockPluginPresentationMapper.UI_STATE_UNLOCKED));
    }

    @Test
    public void prearmedKeyguardRenderCannotMoveTheFirstFrame() {
        assertEquals(PixelClockNonLockscreenAodPrearmPolicy.Decision.HOLD_INTERMEDIATE,
                PixelClockNonLockscreenAodPrearmPolicy.route(
                        true, PixelClockPluginPresentationMapper.UI_STATE_KEYGUARD));
    }

    @Test
    public void realAodRenderConsumesThePrearm() {
        assertEquals(PixelClockNonLockscreenAodPrearmPolicy.Decision.CONSUME_AOD,
                PixelClockNonLockscreenAodPrearmPolicy.route(
                        true, PixelClockPluginPresentationMapper.UI_STATE_AOD));
        assertEquals(PixelClockNonLockscreenAodPrearmPolicy.Decision.CONSUME_AOD,
                PixelClockNonLockscreenAodPrearmPolicy.route(
                        true, PixelClockPluginPresentationMapper.UI_STATE_PANORAMIC_AOD));
    }

    @Test
    public void normalClockPluginRoutingIsUnchangedWithoutPrearm() {
        assertEquals(PixelClockNonLockscreenAodPrearmPolicy.Decision.PASS,
                PixelClockNonLockscreenAodPrearmPolicy.route(
                        false, PixelClockPluginPresentationMapper.UI_STATE_UNLOCKED));
        assertEquals(PixelClockNonLockscreenAodPrearmPolicy.Decision.PASS,
                PixelClockNonLockscreenAodPrearmPolicy.route(
                        false, PixelClockPluginPresentationMapper.UI_STATE_AOD));
    }
}
