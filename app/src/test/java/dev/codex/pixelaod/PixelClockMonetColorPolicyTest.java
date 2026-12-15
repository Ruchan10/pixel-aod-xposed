package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockMonetColorPolicyTest {
    @Test
    public void detectsAchromaticAndChromaticColors() {
        assertTrue(PixelClockMonetColorPolicy.isAchromatic(0xFFFFFFFF));
        assertTrue(PixelClockMonetColorPolicy.isAchromatic(0xFFFEFDFE));
        assertTrue(PixelClockMonetColorPolicy.isAchromatic(0xFF808080));
        assertTrue(PixelClockMonetColorPolicy.isAchromatic(0xFF101214));
        assertFalse(PixelClockMonetColorPolicy.isAchromatic(0xFF50B2B8));
        assertFalse(PixelClockMonetColorPolicy.isAchromatic(0xFFA8EFEC));
        assertFalse(PixelClockMonetColorPolicy.isAchromatic(0xFFD9534F));
    }

    @Test
    public void prefersFullChromaLightTone90OverDesaturatedDarkTone90() {
        assertEquals(0xFFA8EFF2, PixelClockMonetColorPolicy.selectSystemTone90(
                0xFFA8EFF2, 0xFFB7ECEE));
        assertEquals(0xFFA8EFEC, PixelClockMonetColorPolicy.selectSystemTone90(
                0, 0xFFA8EFEC));
        assertEquals(0xFFA8EFEC, PixelClockMonetColorPolicy.selectSystemTone90(
                0xFFFEFDFE, 0xFFA8EFEC));
    }

    @Test
    public void preservesChromaticSystemAccentTone90() {
        int resolved = PixelClockMonetColorPolicy.resolveClockMonetTone90(
                0xFFA8EFEC, 0xFFD9534F, 0xFFCDE5FF);
        assertEquals(0xFFA8EFEC, resolved);
    }

    @Test
    public void derivesTealTone90WhenColorOsSystemAccentIsNearWhite() {
        int resolved = PixelClockMonetColorPolicy.resolveClockMonetTone90(
                0xFFFEFDFE, 0xFF50B2B8, 0xFFCDE5FF);
        int a = (resolved >>> 24) & 0xFF;
        int r = (resolved >>> 16) & 0xFF;
        int g = (resolved >>> 8) & 0xFF;
        int b = resolved & 0xFF;
        assertEquals(0xFF, a);
        assertFalse(PixelClockMonetColorPolicy.isAchromatic(resolved));
        assertTrue(g >= 220);
        assertTrue(b >= 220);
        assertTrue(r >= 140 && r <= 200);
        assertTrue(g - r >= 40);
        assertTrue(b - r >= 40);
    }

    @Test
    public void derivesHueConsistentTone90PastelsAcrossColorWheel() {
        int redTone = PixelClockMonetColorPolicy.deriveTone90FromSeed(0xFFD9534F);
        assertTrue(((redTone >>> 16) & 0xFF) > ((redTone >>> 8) & 0xFF));
        assertTrue(((redTone >>> 16) & 0xFF) > (redTone & 0xFF));
        assertTrue(((redTone >>> 8) & 0xFF) >= 200);

        int greenTone = PixelClockMonetColorPolicy.deriveTone90FromSeed(0xFF4CAF50);
        assertTrue(((greenTone >>> 8) & 0xFF) > ((greenTone >>> 16) & 0xFF));
        assertTrue(((greenTone >>> 8) & 0xFF) > (greenTone & 0xFF));
        assertTrue(((greenTone >>> 8) & 0xFF) >= 225);

        int blueTone = PixelClockMonetColorPolicy.deriveTone90FromSeed(0xFF3B7DD8);
        assertTrue((blueTone & 0xFF) > ((blueTone >>> 16) & 0xFF));
        assertTrue((blueTone & 0xFF) >= 235);

        assertEquals(PixelClockMonetColorPolicy.NEUTRAL_TONE_90,
                PixelClockMonetColorPolicy.deriveTone90FromSeed(0xFF777777));
    }

    @Test
    public void fallsBackCleanlyWhenBothSystemAndWallpaperAreAchromatic() {
        assertEquals(0xFFFEFDFE, PixelClockMonetColorPolicy.resolveClockMonetTone90(
                0xFFFEFDFE, 0xFF888888, 0xFFCDE5FF));
        assertEquals(0xFFCDE5FF, PixelClockMonetColorPolicy.resolveClockMonetTone90(
                0, 0, 0xFFCDE5FF));
    }
}
