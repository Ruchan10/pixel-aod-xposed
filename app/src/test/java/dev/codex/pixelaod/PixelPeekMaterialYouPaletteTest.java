package dev.codex.pixelaod;

import java.util.Locale;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
        assertEquals("刚刚", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 15_000L, Locale.SIMPLIFIED_CHINESE));
        assertEquals("now", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 15_000L, Locale.US));
        assertEquals("5 分钟", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 5 * 60_000L, Locale.SIMPLIFIED_CHINESE));
        assertEquals("5m", PixelPeekNotificationContent.formatRelativeTime(
                base, base + 5 * 60_000L, Locale.US));
    }

    @Test
    public void nearWhiteAccentsFallBackToTonalSurfaceAndChromaticAccentsKeepContrast() {
        PixelPeekMaterialYouPalette.CardColors darkCard =
                PixelPeekMaterialYouPalette.resolveCardColors(
                        true, 0xff2c3131, 0xff3b4a5a, 0xff465264);

        assertTrue(PixelPeekMaterialYouPalette.isNearWhiteAchromatic(0xffffffff));
        assertTrue(PixelPeekMaterialYouPalette.isNearWhiteAchromatic(0xfff5f6f7));
        assertFalse(PixelPeekMaterialYouPalette.isNearWhiteAchromatic(0xffffeb3b));
        assertEquals(darkCard.avatarFallbackBackground,
                PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(0xffffffff, darkCard));
        assertTrue(PixelPeekMaterialYouPalette.contrastRatio(
                PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(0xffffffff, darkCard),
                PixelPeekMaterialYouPalette.resolveAvatarFallbackIconTint(0xffffffff, darkCard)) >= 3.0f);
        assertEquals(0xffffeb3b,
                PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(0xffffeb3b, darkCard));
        assertEquals(PixelPeekMaterialYouPalette.DARK_ICON_ON_LIGHT_BG,
                PixelPeekMaterialYouPalette.resolveAvatarFallbackIconTint(0xffffeb3b, darkCard));
        assertEquals(PixelPeekMaterialYouPalette.LIGHT_ICON_ON_DARK_BG,
                PixelPeekMaterialYouPalette.resolveAvatarFallbackIconTint(0xffff4500, darkCard));
        assertEquals(PixelPeekMaterialYouPalette.LIGHT_ICON_ON_DARK_BG,
                PixelPeekMaterialYouPalette.resolveAvatarFallbackIconTint(0xff039be5, darkCard));
    }

    @Test
    public void zeroAccentUsesDimmedTonalSurfaceAndGuaranteesMinimumIconContrast() {
        PixelPeekMaterialYouPalette.CardColors washedLightCard =
                PixelPeekMaterialYouPalette.resolveCardColors(
                        false, 0xfff2f4f7, 0xffffffff, 0xffdce6f2);
        int bg = PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(0, washedLightCard);
        int tint = PixelPeekMaterialYouPalette.resolveAvatarFallbackIconTint(0, washedLightCard);
        int maxChannel = Math.max((bg >>> 16) & 0xff,
                Math.max((bg >>> 8) & 0xff, bg & 0xff));
        assertTrue(maxChannel <= 200);
        assertTrue(PixelPeekMaterialYouPalette.contrastRatio(bg, tint) >= 3.0f);
        assertEquals(PixelPeekMaterialYouPalette.DARK_ICON_ON_LIGHT_BG, tint);
    }

    @Test
    public void unredactedVendorMessageMatcherAcceptsEllipsizedAndPrefixedBodiesOnly() {
        assertTrue(PixelPeekNotificationController.isUnredactedVendorMessage(
                "Hello world", "Hello world", null));
        assertTrue(PixelPeekNotificationController.isUnredactedVendorMessage(
                "Hello world\u2026", "Hello world from Telegram", null));
        assertTrue(PixelPeekNotificationController.isUnredactedVendorMessage(
                "Alice: See you soon", "See you soon", null));
        assertTrue(PixelPeekNotificationController.isUnredactedVendorMessage(
                "Alice: Hello world…", "Hello world from Telegram", null));
        assertFalse(PixelPeekNotificationController.isUnredactedVendorMessage(
                "隐藏了敏感通知内容", "Actual private message", null));
        assertFalse(PixelPeekNotificationController.isUnredactedVendorMessage(
                "1 new message", "Actual private message", null));
        assertFalse(PixelPeekNotificationController.isUnredactedVendorMessage(
                "", "Actual private message", null));
    }

    @Test
    public void nearBlackAndLowContrastAccentsFallBackAndTransparentColorIconsNeverGetWhiteBacking() {
        PixelPeekMaterialYouPalette.CardColors darkCard =
                PixelPeekMaterialYouPalette.resolveCardColors(
                        true, 0xff2c3131, 0xff3b4a5a, 0xff465264);
        PixelPeekMaterialYouPalette.CardColors lightCard =
                PixelPeekMaterialYouPalette.resolveCardColors(
                        false, 0xfff2f4f7, 0xff4b6078, 0xffdce6f2);

        assertTrue(PixelPeekMaterialYouPalette.isNearBlackAchromatic(0xff101010));
        assertFalse(PixelPeekMaterialYouPalette.isUsableAccentForCard(0xff101010, darkCard));
        assertFalse(PixelPeekMaterialYouPalette.isUsableAccentForCard(0xff2a3232, darkCard));
        assertEquals(darkCard.avatarFallbackBackground,
                PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(0xff101010, darkCard));
        // Gemini/Google colorful transparent emblems render directly with NO white circle backing.
        assertEquals(PixelPeekMaterialYouPalette.TRANSPARENT_ICON_NO_BACKING,
                PixelPeekMaterialYouPalette.resolveTransparentColorIconBacking(0.25f, darkCard));
        assertEquals(PixelPeekMaterialYouPalette.TRANSPARENT_ICON_NO_BACKING,
                PixelPeekMaterialYouPalette.resolveTransparentColorIconBacking(0.45f, darkCard));
        assertEquals(PixelPeekMaterialYouPalette.TRANSPARENT_ICON_NO_BACKING,
                PixelPeekMaterialYouPalette.resolveTransparentColorIconBacking(0.85f, darkCard));
        assertEquals(PixelPeekMaterialYouPalette.TRANSPARENT_ICON_NO_BACKING,
                PixelPeekMaterialYouPalette.resolveTransparentColorIconBacking(0.25f, lightCard));
        // Only an extremely dark emblem on a dark card gets a subtle dark tonal surface, never white.
        assertEquals(darkCard.avatarFallbackBackground,
                PixelPeekMaterialYouPalette.resolveTransparentColorIconBacking(0.04f, darkCard));
    }
}