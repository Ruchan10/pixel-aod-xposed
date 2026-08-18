package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public final class PixelClockAodEntryNormalizationPolicyTest {
    @Test
    public void partialAodNotificationsEnterSmallOnTheFirstFrame() {
        PixelClockPresentationModel raw = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.LARGE,
                true,
                true,
                PixelClockPresentationModel.AodContent.notifications(2));

        PixelClockPresentationModel normalized =
                PixelClockAodEntryNormalizationPolicy.normalizeUnlockedEntry(raw);

        assertEquals(PixelClockPresentationModel.Scene.SMALL, normalized.requestedScene());
        assertEquals(PixelClockPresentationModel.Scene.SMALL, normalized.visualScene());
    }

    @Test
    public void partialAodMediaEntersSmallOnTheFirstFrame() {
        PixelClockPresentationModel raw = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.LARGE,
                true,
                true,
                PixelClockPresentationModel.AodContent.media(0));

        PixelClockPresentationModel normalized =
                PixelClockAodEntryNormalizationPolicy.normalizeUnlockedEntry(raw);

        assertEquals(PixelClockPresentationModel.Scene.SMALL, normalized.requestedScene());
        assertEquals(PixelClockPresentationModel.Scene.SMALL, normalized.visualScene());
    }

    @Test
    public void partialAodWithoutContentKeepsLargeEntry() {
        PixelClockPresentationModel raw = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.LARGE,
                true,
                true,
                PixelClockPresentationModel.AodContent.none());

        PixelClockPresentationModel normalized =
                PixelClockAodEntryNormalizationPolicy.normalizeUnlockedEntry(raw);

        assertEquals(PixelClockPresentationModel.Scene.LARGE, normalized.requestedScene());
        assertEquals(PixelClockPresentationModel.Scene.LARGE, normalized.visualScene());
    }

    @Test
    public void nonPartialPresentationIsNotRewritten() {
        PixelClockPresentationModel lockscreen = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.SMALL,
                false,
                false,
                PixelClockPresentationModel.AodContent.notifications(2));

        assertSame(lockscreen,
                PixelClockAodEntryNormalizationPolicy.normalizeUnlockedEntry(lockscreen));
    }
}
