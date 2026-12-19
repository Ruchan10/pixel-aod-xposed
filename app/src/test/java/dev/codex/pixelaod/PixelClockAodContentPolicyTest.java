package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class PixelClockAodContentPolicyTest {
    @Test
    public void noContentKeepsLargeAodSurface() {
        PixelClockPresentationModel.AodContent content =
                PixelClockAodContentPolicy.fromSemanticState(false, 0);

        assertEquals(PixelClockPresentationModel.AodContent.Kind.NONE, content.kind());
        assertEquals(0, content.notificationIconCount());
    }

    @Test
    public void notificationsSelectPartialSmallSurface() {
        PixelClockPresentationModel.AodContent content =
                PixelClockAodContentPolicy.fromSemanticState(false, 3);

        assertEquals(PixelClockPresentationModel.AodContent.Kind.NOTIFICATIONS, content.kind());
        assertEquals(3, content.notificationIconCount());
    }

    @Test
    public void mediaOnlyRetainsMediaWithZeroNotificationIcons() {
        PixelClockPresentationModel.AodContent content =
                PixelClockAodContentPolicy.fromSemanticState(true, 0);

        assertEquals(PixelClockPresentationModel.AodContent.Kind.MEDIA, content.kind());
        assertEquals(0, content.notificationIconCount());
    }

    @Test
    public void mediaAndNotificationsKeepMediaAndIconCount() {
        PixelClockPresentationModel.AodContent content =
                PixelClockAodContentPolicy.fromSemanticState(true, 4);

        assertEquals(PixelClockPresentationModel.AodContent.Kind.MEDIA, content.kind());
        assertEquals(4, content.notificationIconCount());
    }

    @Test
    public void liveUpdateOnlySelectsLiveUpdateContentKind() {
        PixelClockPresentationModel.AodContent content =
                PixelClockAodContentPolicy.fromSemanticState(false, 2, true);

        assertEquals(PixelClockPresentationModel.AodContent.Kind.LIVE_UPDATE, content.kind());
        assertEquals(2, content.notificationIconCount());
        assertEquals(true, content.hasLiveUpdate());
    }

    @Test
    public void mediaAndLiveUpdateRetainsMediaKindAndLiveUpdateFlag() {
        PixelClockPresentationModel.AodContent content =
                PixelClockAodContentPolicy.fromSemanticState(true, 1, true);

        assertEquals(PixelClockPresentationModel.AodContent.Kind.MEDIA, content.kind());
        assertEquals(1, content.notificationIconCount());
        assertEquals(true, content.hasLiveUpdate());
    }
}
