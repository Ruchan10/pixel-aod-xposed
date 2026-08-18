package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockAodTransitionPolicyTest {
    @Test
    public void animatedEntryStaysActiveThroughThe550MillisecondTargetWindow() {
        PixelClockAodTransitionPolicy.EntryState staged =
                PixelClockAodTransitionPolicy.EntryState.begin(7L, true,
                        PixelClockPresentationModel.AodContent.none());
        PixelClockAodTransitionPolicy.EntryState active = staged.afterAnimationFrame();

        assertTrue(active.isActiveAt(0L));
        assertTrue(active.isActiveAt(549L));
        assertFalse(active.isActiveAt(550L));
        assertEquals(550L, active.completionDelayMillis());
    }

    @Test
    public void staleEntryCompletionCannotFinishTheCurrentGeneration() {
        PixelClockAodTransitionPolicy.EntryState active =
                PixelClockAodTransitionPolicy.EntryState.begin(7L, true,
                        PixelClockPresentationModel.AodContent.notifications(1)).afterAnimationFrame()
                        .defer(PixelClockPresentationModel.AodContent.notifications(2));

        assertEquals(PixelClockAodTransitionPolicy.EntryCompletion.STALE,
                active.completion(7L, 8L, PixelClockPresentationModel.AodContent.none(), false));
    }

    @Test
    public void deferredSameSurfaceBindsDirectlyButSceneChangeUsesLiveCrossfade() {
        PixelClockAodTransitionPolicy.EntryState active =
                PixelClockAodTransitionPolicy.EntryState.begin(7L, true,
                        PixelClockPresentationModel.AodContent.notifications(1)).afterAnimationFrame()
                        .defer(PixelClockPresentationModel.AodContent.notifications(2));

        assertEquals(PixelClockAodTransitionPolicy.EntryCompletion.BIND_DIRECT,
                active.completion(7L, 7L, PixelClockPresentationModel.AodContent.notifications(1),
                        true));
        PixelClockAodTransitionPolicy.EntryState sceneChanging =
                PixelClockAodTransitionPolicy.EntryState.begin(7L, true,
                        PixelClockPresentationModel.AodContent.notifications(1)).afterAnimationFrame()
                        .defer(PixelClockPresentationModel.AodContent.none());
        assertEquals(PixelClockAodTransitionPolicy.EntryCompletion.LIVE_CROSSFADE,
                sceneChanging.completion(7L, 7L,
                        PixelClockPresentationModel.AodContent.notifications(1), true));
    }

    @Test
    public void liveCrossfadeCoalescesWithoutRestartingGeneration() {
        PixelClockAodTransitionPolicy.LiveState first =
                PixelClockAodTransitionPolicy.LiveState.crossfade(10L,
                        PixelClockPresentationModel.AodContent.notifications(1));
        PixelClockAodTransitionPolicy.LiveState latest = first.defer(
                PixelClockPresentationModel.AodContent.media(0));

        assertEquals(10L, latest.generation());
        assertEquals(PixelClockPresentationModel.AodContent.Kind.MEDIA,
                latest.deferred().kind());
        assertEquals(PixelClockAodTransitionPolicy.LiveCompletion.STALE,
                latest.finishIn(9L));
        assertEquals(PixelClockAodTransitionPolicy.LiveCompletion.APPLY_DEFERRED,
                latest.finishIn(10L));
    }

    @Test
    public void livePredrawRequiresCurrentGenerationAndPartialAod() {
        assertTrue(PixelClockAodTransitionPolicy.acceptsLivePreDraw(12L, 12L, true));
        assertFalse(PixelClockAodTransitionPolicy.acceptsLivePreDraw(11L, 12L, true));
        assertFalse(PixelClockAodTransitionPolicy.acceptsLivePreDraw(12L, 12L, false));
    }

    @Test
    public void repeatedSemanticSnapshotDoesNotRestartLiveTargetAnimation() {
        assertFalse(PixelClockAodTransitionPolicy.shouldRetargetLiveContent(
                PixelClockPresentationModel.AodContent.notifications(4),
                PixelClockPresentationModel.AodContent.notifications(4)));
        assertFalse(PixelClockAodTransitionPolicy.shouldRetargetLiveContent(
                PixelClockPresentationModel.AodContent.media(2),
                PixelClockPresentationModel.AodContent.media(2)));
    }

    @Test
    public void actualSemanticContentChangeStillRetargetsLiveAod() {
        assertTrue(PixelClockAodTransitionPolicy.shouldRetargetLiveContent(
                PixelClockPresentationModel.AodContent.notifications(4),
                PixelClockPresentationModel.AodContent.notifications(5)));
        assertTrue(PixelClockAodTransitionPolicy.shouldRetargetLiveContent(
                PixelClockPresentationModel.AodContent.notifications(4),
                PixelClockPresentationModel.AodContent.media(4)));
    }
}
