package dev.codex.pixelaod;

/** Pure state-derived decision for the first render-driven callback leaving AOD. */
final class PixelClockAodExitTransitionPolicy {
    enum Decision {
        PRESENT_LOCKSCREEN,
        NORMAL
    }

    private PixelClockAodExitTransitionPolicy() {
    }

    static Decision decide(boolean renderDriven, boolean previousPresentationWasDozing,
            boolean interactive, PixelClockPluginPresentationMapper.Action currentAction,
            PixelClockPresentationModel.Scene lockscreenScene) {
        return renderDriven
                && previousPresentationWasDozing
                && interactive
                && currentAction == PixelClockPluginPresentationMapper.Action.HIDE
                && lockscreenScene != null
                ? Decision.PRESENT_LOCKSCREEN : Decision.NORMAL;
    }

    static boolean animationAllowed(boolean renderDriven, boolean rawUiStateAnimating) {
        return renderDriven && rawUiStateAnimating;
    }
}
