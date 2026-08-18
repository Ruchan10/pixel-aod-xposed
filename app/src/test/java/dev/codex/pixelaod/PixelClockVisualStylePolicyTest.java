package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockVisualStylePolicyTest {
    @Test
    public void lockscreenFallsBackToReferenceClockColorAndImmersedIsWhite() {
        assertEquals(-1515784, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, false,
                Integer.MIN_VALUE, Integer.MIN_VALUE));
        assertEquals(0x00123456, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, false,
                0x00123456, Integer.MIN_VALUE));
        assertEquals(0xffffffff, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.IMMERSED, false,
                0x00123456, Integer.MIN_VALUE));
    }

    @Test
    public void aodPrefersAodMonetThenLockscreenMonetThenFallback() {
        assertEquals(0x0000abcd, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, true,
                0x00123456, 0x0000abcd));
        assertEquals(0x00123456, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, true,
                0x00123456, Integer.MIN_VALUE));
        assertEquals(-1515784, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, true,
                Integer.MIN_VALUE, Integer.MIN_VALUE));
    }

    @Test
    public void notificationOverflowUsesTheSameResolvedAccentAsNotificationGlyphs() {
        assertEquals(0xffa1b2c3, PixelClockVisualStylePolicy.notificationOverflowColor(0xffa1b2c3));
        assertEquals(0xff123456, PixelClockVisualStylePolicy.notificationOverflowColor(0xff123456));
    }

    @Test
    public void contextualAodRowUsesTheExactClockAccentAtFullStrength() {
        assertEquals(0xffa1b2c3, PixelClockVisualStylePolicy.contextualAccentColor(
                PixelClockPresentationModel.Scene.SMALL, true,
                0xff123456, 0xffa1b2c3));
        assertEquals(1f, PixelClockVisualStylePolicy.contextualContentAlpha(true), 0f);
        assertEquals(0f, PixelClockVisualStylePolicy.contextualContentAlpha(false), 0f);
    }

    @Test
    public void informationShadowIsClearedOnlyForImmersedOrPartialMediaInputs() {
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.IMMERSED, false, false, false));
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, true, true, true));
        assertTrue(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.LARGE, false, false, false));
        assertTrue(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, true, true, false));
        assertEquals(1711276032, PixelClockVisualStylePolicy.INFORMATION_SHADOW_COLOR);
        assertEquals(1.5f, PixelClockVisualStylePolicy.INFORMATION_SHADOW_RADIUS_DP, 0f);
        assertEquals(0.5f, PixelClockVisualStylePolicy.INFORMATION_SHADOW_DY_DP, 0f);
    }
}
