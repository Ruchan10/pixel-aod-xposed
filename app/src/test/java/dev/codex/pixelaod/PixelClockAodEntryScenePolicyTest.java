package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public final class PixelClockAodEntryScenePolicyTest {
    @Test
    public void partialAodNotificationsNormalizeTheStagedTargetToSmall() {
        PixelClockPresentationModel.Scene normalized =
                PixelClockAodEntryScenePolicy.normalizeRequestedScene(
                        PixelClockPresentationModel.Scene.SMALL,
                        true,
                        PixelClockPresentationModel.AodContent.notifications(5));

        assertEquals(PixelClockPresentationModel.Scene.SMALL, normalized);
        assertNotEquals(PixelClockPresentationModel.Scene.LARGE, normalized);
    }

    @Test
    public void partialAodNotificationsOverrideAnAccidentallyLargeCallerTarget() {
        assertEquals(PixelClockPresentationModel.Scene.SMALL,
                PixelClockAodEntryScenePolicy.normalizeRequestedScene(
                        PixelClockPresentationModel.Scene.LARGE,
                        true,
                        PixelClockPresentationModel.AodContent.notifications(5)));
    }

    @Test
    public void partialAodWithoutContentUsesLarge() {
        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                PixelClockAodEntryScenePolicy.normalizeRequestedScene(
                        PixelClockPresentationModel.Scene.SMALL,
                        true,
                        PixelClockPresentationModel.AodContent.none()));
    }

    @Test
    public void nonPartialAodRetainsTheLegitimateRequestedScene() {
        assertEquals(PixelClockPresentationModel.Scene.IMMERSED,
                PixelClockAodEntryScenePolicy.normalizeRequestedScene(
                        PixelClockPresentationModel.Scene.IMMERSED,
                        false,
                        PixelClockPresentationModel.AodContent.notifications(5)));
    }
}
