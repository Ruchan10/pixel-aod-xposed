package dev.codex.pixelaod;

import java.util.Locale;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class PixelPeekMaterialYouPaletteTest {
    @Test
    public void currentTealPaletteKeepsNeutralSurfaceWithSubtlePrimaryTint() {
        int neutral = 0xff2c3131;
        int primary = 0xff003738;

        int color = PixelPeekMaterialYouPalette.blendAndLimit(neutral, primary, 0.10f, 56);

        assertEquals(0xff283232, color);
    }

    @Test
    public void brightPaletteIsLimitedForAodUse() {
        int color = PixelPeekMaterialYouPalette.blendAndLimit(
                0xff707070, 0xff00ffff, 0.25f, 56);

        int red = (color >>> 16) & 0xff;
        int green = (color >>> 8) & 0xff;
        int blue = color & 0xff;
        assertTrue(Math.max(red, Math.max(green, blue)) <= 56);
    }

    @Test
    public void zeroTintReturnsNeutralWhenAlreadyWithinAodBudget() {
        assertEquals(0xff283030, PixelPeekMaterialYouPalette.blendAndLimit(
                0xff283030, 0xff00ffff, 0f, 56));
    }

    @Test
    public void lightModeAmbientCardUsesDimmedM3SurfaceAndLightPill() {
        PixelPeekMaterialYouPalette.CardColors colors =
                PixelPeekMaterialYouPalette.resolveCardColors(
                        false, 0xfff2f4f7, 0xff4b6078, 0xffdce6f2);

        int r = (colors.cardBackground >>> 16) & 0xff;
        int g = (colors.cardBackground >>> 8) & 0xff;
        int b = colors.cardBackground & 0xff;
        assertTrue(r >= 120 && r <= 138);
        assertTrue(g >= 120 && g <= 138);
        assertTrue(b >= 120 && b <= 138);
        int pillR = (colors.pillBackground >>> 16) & 0xff;
        assertTrue(pillR > r);
    }

    @Test
    public void darkModeAmbientCardStaysWithinOledChannelBudget() {
        PixelPeekMaterialYouPalette.CardColors colors =
                PixelPeekMaterialYouPalette.resolveCardColors(
                        true, 0xff2c3131, 0xff3b4a5a, 0xff465264);

        int r = (colors.cardBackground >>> 16) & 0xff;
        int g = (colors.cardBackground >>> 8) & 0xff;
        int b = colors.cardBackground & 0xff;
        assertTrue(Math.max(r, Math.max(g, b)) <= 56);
    }

    @Test
    public void relativeTimestampMatchesAndroid17ChineseAndEnglishLabels() {
        long base = 1_700_000_000_000L;
        assertEquals("åˆšåˆš", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 15_000L, Locale.SIMPLIFIED_CHINESE));
        assertEquals("now", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 15_000L, Locale.US));
        assertEquals("5 åˆ†é’Ÿ", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 5 * 60_000L, Locale.SIMPLIFIED_CHINESE));
        assertEquals("5m", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 5 * 60_000L, Locale.US));
    }
}