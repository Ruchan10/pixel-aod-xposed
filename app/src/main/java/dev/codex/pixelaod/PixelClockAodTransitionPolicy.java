package dev.codex.pixelaod;

/** Pure timing and generation policy for the Pixel AOD entry/live-content transactions. */
final class PixelClockAodTransitionPolicy {
    static final long ENTRY_ANIMATION_DURATION_MS = 550L;

    enum EntryCompletion {
        STALE,
        NO_UPDATE,
        BIND_DIRECT,
        LIVE_CROSSFADE
    }

    enum LiveCompletion {
        STALE,
        NO_UPDATE,
        APPLY_DEFERRED
    }

    private PixelClockAodTransitionPolicy() {
    }

    static boolean acceptsLivePreDraw(long callbackGeneration, long currentGeneration,
            boolean partialAodActive) {
        return callbackGeneration == currentGeneration && partialAodActive;
    }

    static boolean sameContent(PixelClockPresentationModel.AodContent first,
            PixelClockPresentationModel.AodContent second) {
        PixelClockPresentationModel.AodContent left = first == null
                ? PixelClockPresentationModel.AodContent.none() : first;
        PixelClockPresentationModel.AodContent right = second == null
                ? PixelClockPresentationModel.AodContent.none() : second;
        return left.kind() == right.kind()
                && left.notificationIconCount() == right.notificationIconCount()
                && left.hasLiveUpdate() == right.hasLiveUpdate();
    }

    static boolean shouldRetargetLiveContent(PixelClockPresentationModel.AodContent current,
            PixelClockPresentationModel.AodContent next) {
        return !sameContent(current, next);
    }

    private static PixelClockPresentationModel.Scene partialSceneFor(
            PixelClockPresentationModel.AodContent content) {
        return (content == null
                ? PixelClockPresentationModel.AodContent.none() : content).kind()
                == PixelClockPresentationModel.AodContent.Kind.NONE
                ? PixelClockPresentationModel.Scene.LARGE
                : PixelClockPresentationModel.Scene.SMALL;
    }

    static final class EntryState {
        private enum Phase {
            WAITING_FOR_FRAME,
            ANIMATING,
            FINISHED
        }

        private final long generation;
        private final boolean animate;
        private final Phase phase;
        private final PixelClockPresentationModel.AodContent stagedContent;
        private final PixelClockPresentationModel.AodContent deferredContent;

        private EntryState(long generation, boolean animate, Phase phase,
                PixelClockPresentationModel.AodContent stagedContent,
                PixelClockPresentationModel.AodContent deferredContent) {
            this.generation = generation;
            this.animate = animate;
            this.phase = phase;
            this.stagedContent = stagedContent;
            this.deferredContent = deferredContent;
        }

        static EntryState begin(long generation, boolean animate,
                PixelClockPresentationModel.AodContent stagedContent) {
            return new EntryState(generation, animate, Phase.WAITING_FOR_FRAME,
                    stagedContent == null ? PixelClockPresentationModel.AodContent.none()
                            : stagedContent,
                    null);
        }

        EntryState afterAnimationFrame() {
            return new EntryState(generation, animate,
                    animate ? Phase.ANIMATING : Phase.FINISHED,
                    stagedContent, deferredContent);
        }

        EntryState defer(PixelClockPresentationModel.AodContent content) {
            return new EntryState(generation, animate, phase, stagedContent,
                    content == null ? PixelClockPresentationModel.AodContent.none() : content);
        }

        boolean isActiveAt(long elapsedMillis) {
            if (phase == Phase.WAITING_FOR_FRAME) {
                return true;
            }
            return phase == Phase.ANIMATING && elapsedMillis < completionDelayMillis();
        }

        long completionDelayMillis() {
            return animate ? ENTRY_ANIMATION_DURATION_MS : 0L;
        }

        EntryCompletion completion(long callbackGeneration, long currentGeneration,
                PixelClockPresentationModel.AodContent currentContent, boolean partialAodActive) {
            if (callbackGeneration != generation || callbackGeneration != currentGeneration
                    || phase == Phase.FINISHED) {
                return EntryCompletion.STALE;
            }
            if (deferredContent == null || sameContent(deferredContent, currentContent)) {
                return EntryCompletion.NO_UPDATE;
            }
            return partialAodActive
                    && partialSceneFor(currentContent) != partialSceneFor(deferredContent)
                    ? EntryCompletion.LIVE_CROSSFADE : EntryCompletion.BIND_DIRECT;
        }

        long generation() {
            return generation;
        }

        PixelClockPresentationModel.AodContent stagedContent() {
            return stagedContent;
        }

        PixelClockPresentationModel.AodContent deferredContent() {
            return deferredContent;
        }
    }

    static final class LiveState {
        private final long generation;
        private final PixelClockPresentationModel.AodContent deferred;

        private LiveState(long generation, PixelClockPresentationModel.AodContent deferred) {
            this.generation = generation;
            this.deferred = deferred;
        }

        static LiveState crossfade(long generation,
                PixelClockPresentationModel.AodContent initialContent) {
            return new LiveState(generation, initialContent);
        }

        LiveState defer(PixelClockPresentationModel.AodContent content) {
            return new LiveState(generation, content);
        }

        LiveCompletion finishIn(long callbackGeneration) {
            if (callbackGeneration != generation) {
                return LiveCompletion.STALE;
            }
            return deferred == null ? LiveCompletion.NO_UPDATE : LiveCompletion.APPLY_DEFERRED;
        }

        long generation() {
            return generation;
        }

        PixelClockPresentationModel.AodContent deferred() {
            return deferred;
        }
    }
}
