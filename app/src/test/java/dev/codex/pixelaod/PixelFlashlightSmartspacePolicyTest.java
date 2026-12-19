package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelFlashlightSmartspacePolicyTest {
    @Test
    public void lockscreenCardShowsTwoLinesAndAodCardStaysSingleLine() {
        ContextualAtAGlanceCard lockscreenCard = PixelFlashlightSmartspacePolicy.buildCard(
                true, true, false, "Flashlight on", "Tap to turn off");
        assertTrue(lockscreenCard.isVisible());
        assertEquals(ContextualAtAGlanceCard.Kind.FLASHLIGHT, lockscreenCard.kind);
        assertEquals(ContextualAtAGlanceCard.IconKind.FLASHLIGHT, lockscreenCard.iconKind);
        assertEquals("Flashlight on", lockscreenCard.text);
        assertEquals("Tap to turn off", lockscreenCard.subtitle);

        ContextualAtAGlanceCard aodCard = PixelFlashlightSmartspacePolicy.buildCard(
                true, true, true, "Flashlight on", "Tap to turn off");
        assertTrue(aodCard.isVisible());
        assertEquals("Flashlight on", aodCard.text);
        assertEquals("Tap to turn off", aodCard.subtitle);
    }

    @Test
    public void disabledOrInactiveTorchReturnsNone() {
        assertFalse(PixelFlashlightSmartspacePolicy.buildCard(
                false, true, false, "Flashlight on", "Tap to turn off").isVisible());
        assertFalse(PixelFlashlightSmartspacePolicy.buildCard(
                true, false, false, "Flashlight on", "Tap to turn off").isVisible());
    }

    @Test
    public void aodFlashlightReminderUsesLegibleTypographyAndIconSizing() {
        assertEquals(PixelFlashlightSmartspacePolicy.AOD_TEXT_SIZE_DP,
                PixelFlashlightSmartspacePolicy.textSizeDp(false, 14));
        assertEquals(18, PixelFlashlightSmartspacePolicy.textSizeDp(true, 18));
        assertEquals(PixelFlashlightSmartspacePolicy.AOD_ICON_SIZE_DP,
                PixelFlashlightSmartspacePolicy.iconSizeDp(false));
        assertEquals(PixelFlashlightSmartspacePolicy.LOCKSCREEN_ICON_SIZE_DP,
                PixelFlashlightSmartspacePolicy.iconSizeDp(true));
        assertEquals(PixelFlashlightSmartspacePolicy.AOD_ICON_END_MARGIN_DP,
                PixelFlashlightSmartspacePolicy.iconEndMarginDp(false));
        assertEquals(PixelFlashlightSmartspacePolicy.LOCKSCREEN_ICON_END_MARGIN_DP,
                PixelFlashlightSmartspacePolicy.iconEndMarginDp(true));
        assertTrue(PixelFlashlightSmartspacePolicy.AOD_TEXT_SIZE_DP >= 22);
        assertTrue(PixelFlashlightSmartspacePolicy.AOD_ICON_SIZE_DP >= 24);
        assertEquals(22, PixelFlashlightSmartspacePolicy.COMPACT_CLOCK_GAP_DP);
        assertEquals(18, PixelFlashlightSmartspacePolicy.COMPACT_INFO_GAP_DP);
        assertEquals(14, PixelFlashlightSmartspacePolicy.LARGE_INFO_GAP_DP);
    }
}
