package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockMediaPolicyTest {
    @Test
    public void onlyPlayingStateIsActiveMediaLikeAntiPixelBuild() {
        assertTrue(PixelClockMediaPolicy.isActivePlaybackState(3));
        assertFalse(PixelClockMediaPolicy.isActivePlaybackState(0));
        assertFalse(PixelClockMediaPolicy.isActivePlaybackState(2));
        assertFalse(PixelClockMediaPolicy.isActivePlaybackState(6));
        assertFalse(PixelClockMediaPolicy.isActivePlaybackState(8));
    }

    @Test
    public void playbackPositionCallbacksDoNotChangeSemanticMediaIdentity() {
        assertTrue(PixelClockMediaPolicy.sameSemanticMedia(true, "pkg", "Title", "Artist",
                true, "pkg", "Title", "Artist"));
        assertFalse(PixelClockMediaPolicy.sameSemanticMedia(true, "pkg", "Title", "Artist",
                false, "pkg", "Title", "Artist"));
        assertFalse(PixelClockMediaPolicy.sameSemanticMedia(true, "pkg", "Title", "Artist",
                true, "pkg", "Other", "Artist"));
        assertFalse(PixelClockMediaPolicy.sameSemanticMedia(true, "pkg", "Title", "Artist",
                true, "other.pkg", "Title", "Artist"));
    }
}
