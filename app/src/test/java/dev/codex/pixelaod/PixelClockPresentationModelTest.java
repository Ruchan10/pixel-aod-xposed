package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockPresentationModelTest {
    @Test
    public void nonDozingPreservesEveryRequestedScene() {
        for (PixelClockPresentationModel.Scene scene
                : PixelClockPresentationModel.Scene.values()) {
            PixelClockPresentationModel model = new PixelClockPresentationModel(
                    scene,
                    false,
                    true,
                    PixelClockPresentationModel.AodContent.media(0));

            assertEquals(scene, model.visualScene());
            assertFalse(model.showsPartialContent());
        }
    }

    @Test
    public void partialAodWithNonePreservesRequestedSceneAndShowsNoContent() {
        PixelClockPresentationModel model = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.IMMERSED,
                true,
                true,
                PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPresentationModel.Scene.IMMERSED, model.visualScene());
        assertFalse(model.showsPartialContent());
    }

    @Test
    public void partialAodNotificationsUseSmallScene() {
        PixelClockPresentationModel model = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.LARGE,
                true,
                true,
                PixelClockPresentationModel.AodContent.notifications(2));

        assertEquals(PixelClockPresentationModel.Scene.SMALL, model.visualScene());
        assertTrue(model.showsPartialContent());
        assertEquals(PixelClockPresentationModel.AodContent.Kind.NOTIFICATIONS,
                model.content().kind());
        assertEquals(2, model.content().notificationIconCount());
    }

    @Test
    public void mediaOnlyRemainsMediaWithZeroNotificationIcons() {
        PixelClockPresentationModel model = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.LARGE,
                true,
                true,
                PixelClockPresentationModel.AodContent.media(0));

        assertEquals(PixelClockPresentationModel.Scene.SMALL, model.visualScene());
        assertTrue(model.showsPartialContent());
        assertEquals(PixelClockPresentationModel.AodContent.Kind.MEDIA,
                model.content().kind());
        assertEquals(0, model.content().notificationIconCount());
    }

    @Test
    public void mediaWithNotificationIconsUsesSmallSceneAndRetainsCount() {
        PixelClockPresentationModel model = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.IMMERSED,
                true,
                true,
                PixelClockPresentationModel.AodContent.media(3));

        assertEquals(PixelClockPresentationModel.Scene.SMALL, model.visualScene());
        assertTrue(model.showsPartialContent());
        assertEquals(PixelClockPresentationModel.AodContent.Kind.MEDIA,
                model.content().kind());
        assertEquals(3, model.content().notificationIconCount());
    }

    @Test
    public void nonPartialAodPreservesRequestedScene() {
        PixelClockPresentationModel model = new PixelClockPresentationModel(
                PixelClockPresentationModel.Scene.SMALL,
                true,
                false,
                PixelClockPresentationModel.AodContent.notifications(1));

        assertEquals(PixelClockPresentationModel.Scene.SMALL, model.visualScene());
        assertFalse(model.showsPartialContent());
    }

    @Test
    public void timingAndMotionConstantsMatchDesignContract() {
        assertEquals(550L, PixelClockPresentationModel.TARGET_TRANSITION_MS);
        assertEquals(150L, PixelClockPresentationModel.LIVE_FADE_OUT_MS);
        assertEquals(200L, PixelClockPresentationModel.LIVE_FADE_IN_MS);
        assertEquals(0.52f, PixelClockPresentationModel.COLON_START_FRACTION, 0f);
        assertEquals(0.22f, PixelClockPresentationModel.COLON_DURATION_FRACTION, 0f);
        assertEquals(0.2f, PixelClockPresentationModel.MOTION_X1, 0f);
        assertEquals(0.0f, PixelClockPresentationModel.MOTION_Y1, 0f);
        assertEquals(0.0f, PixelClockPresentationModel.MOTION_X2, 0f);
        assertEquals(1.0f, PixelClockPresentationModel.MOTION_Y2, 0f);
    }
}
