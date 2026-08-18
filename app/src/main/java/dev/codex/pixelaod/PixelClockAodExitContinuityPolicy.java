package dev.codex.pixelaod;

/** Pure ownership policy for the AOD-to-lockscreen handoff window. */
final class PixelClockAodExitContinuityPolicy {
    enum Decision {
        KEEP_REPLACEMENT,
        HIDE_REPLACEMENT
    }

    private PixelClockAodExitContinuityPolicy() {
    }

    static Decision decide(boolean handoffPending, boolean previousPresentationWasDozing,
            PixelClockPluginPresentationMapper.Action action) {
        return handoffPending
                && previousPresentationWasDozing
                && action == PixelClockPluginPresentationMapper.Action.HIDE
                ? Decision.KEEP_REPLACEMENT : Decision.HIDE_REPLACEMENT;
    }

    static boolean completesHandoff(boolean handoffPending, boolean nextPresentationIsDozing,
            PixelClockPluginPresentationMapper.Action action) {
        return handoffPending
                && !nextPresentationIsDozing
                && action == PixelClockPluginPresentationMapper.Action.PRESENT;
    }
}
