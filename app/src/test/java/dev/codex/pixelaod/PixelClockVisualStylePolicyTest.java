package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockVisualStylePolicyTest {
    @Test
    public void lockscreenFallsBackToAndroid17Tone90ClockColorAndImmersedIsWhite() {
        assertEquals(0xffcde5ff, PixelClockVisualStylePolicy.clockColor(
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
    public void aodPrefersAodMonetThenLockscreenMonetThenTone90Fallback() {
        assertEquals(0x0000abcd, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, true,
                0x00123456, 0x0000abcd));
        assertEquals(0x00123456, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, true,
                0x00123456, Integer.MIN_VALUE));
        assertEquals(0xffcde5ff, PixelClockVisualStylePolicy.clockColor(
                PixelClockPresentationModel.Scene.LARGE, true,
                Integer.MIN_VALUE, Integer.MIN_VALUE));
    }

    @Test
    public void notificationOverflowUsesTheSameResolvedAccentAsNotificationGlyphs() {
        assertEquals(0xffffffff, PixelClockVisualStylePolicy.notificationOverflowColor(0xffffffff));
        assertEquals(0xffa1b2c3, PixelClockVisualStylePolicy.notificationOverflowColor(0xffa1b2c3));
    }

    @Test
    public void contextualAodRowRendersInCrispWhiteWhileNonDozingFollowsClockColor() {
        assertEquals(0xffffffff, PixelClockVisualStylePolicy.contextualAccentColor(
                PixelClockPresentationModel.Scene.SMALL, true,
                0xff123456, 0xffcde5ff));
        assertEquals(0xff123456, PixelClockVisualStylePolicy.contextualAccentColor(
                PixelClockPresentationModel.Scene.SMALL, false,
                0xff123456, 0xffcde5ff));
        assertEquals(1f, PixelClockVisualStylePolicy.contextualContentAlpha(true), 0f);
        assertEquals(0f, PixelClockVisualStylePolicy.contextualContentAlpha(false), 0f);
    }

    @Test
    public void informationShadowAppliesOnNonImmersedLockscreenAndDisabledOnAod() {
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.IMMERSED, false, false, false));
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, true, true, true));
        assertTrue(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.LARGE, false, false, false));
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, true, true, false));
        assertTrue(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, false, false, false));
    }

    @Test
    public void classicStyleTintsContextualAodWithMonetAndRestoresInformationShadow() {
        assertEquals(0xffcde5ff, PixelClockVisualStylePolicy.contextualAccentColor(
                PixelClockPresentationModel.Scene.SMALL, true,
                0xff123456, 0xffcde5ff, true));
        assertEquals(0xff123456, PixelClockVisualStylePolicy.contextualAccentColor(
                PixelClockPresentationModel.Scene.SMALL, false,
                0xff123456, 0xffcde5ff, true));
        assertTrue(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.LARGE, false, false, false, true));
        assertTrue(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, true, true, false, true));
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.IMMERSED, false, false, false, true));
        assertFalse(PixelClockVisualStylePolicy.shouldApplyInformationShadow(
                PixelClockPresentationModel.Scene.SMALL, true, true, true, true));
    }
}
