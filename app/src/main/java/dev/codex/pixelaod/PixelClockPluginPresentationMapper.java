package dev.codex.pixelaod;

/**
 * Direct ClockPlugin-state mapping for the primary clock host.
 *
 * <p>ClockPlugin does not have a transient "hide replacement" presentation. A non-zero UI state
 * with a known clock size remains a presentation update on the same persistent host. State 0 (or
 * a missing state/size) simply produces no presentation update. Actual host removal belongs to
 * ClockPlugin unload/module teardown, not to the rendered UI-state vocabulary.</p>
 */
final class PixelClockPluginPresentationMapper {
    static final int UI_STATE_UNLOCKED = 1;
    static final int UI_STATE_KEYGUARD = 2;
    static final int UI_STATE_AOD = 3;
    static final int UI_STATE_PANORAMIC_AOD = 5;

    static final int CLOCK_SIZE_SMALL = 0;
    static final int CLOCK_SIZE_LARGE = 1;
    static final int CLOCK_SIZE_IMMERSED = 2;

    // HIDE is retained only so old pure-policy tests/source still compile while the runtime no
    // longer produces or consumes it. Pixel reference syncHost never hides the replacement for a
    // transient rendered UI state.
    enum Action {
        PRESENT,
        HIDE,
        HOLD
    }

    static final class Mapping {
        private final Action action;
        private final PixelClockPresentationModel presentation;
        private final boolean animate;

        private Mapping(Action action, PixelClockPresentationModel presentation,
                boolean animate) {
            this.action = action;
            this.presentation = presentation;
            this.animate = animate;
        }

        static Mapping present(PixelClockPresentationModel presentation, boolean animate) {
            return new Mapping(Action.PRESENT, presentation, animate);
        }

        static Mapping hold() {
            return new Mapping(Action.HOLD, null, false);
        }

        Action action() {
            return action;
        }

        PixelClockPresentationModel presentation() {
            return presentation;
        }

        boolean animate() {
            return animate;
        }
    }

    private PixelClockPluginPresentationMapper() {
    }

    static Mapping map(Integer uiState, Integer clockSizeState, boolean animate,
            PixelClockPresentationModel.AodContent content) {
        return mapReference(uiState, clockSizeState, null, animate, content);
    }

    /**
     * Resolves the active presentation branch from ClockPlugin render state.
     *
     * @param lastLockscreenScene the last known non-AOD scene, used only by panoramic AOD when the
     *                            vendor size tracker is temporarily unavailable.
     */
    static Mapping mapReference(Integer uiState, Integer clockSizeState,
            PixelClockPresentationModel.Scene lastLockscreenScene, boolean animate,
            PixelClockPresentationModel.AodContent content) {
        if (uiState == null || uiState == 0) {
            return Mapping.hold();
        }

        PixelClockPresentationModel.AodContent safeContent = content == null
                ? PixelClockPresentationModel.AodContent.none() : content;
        boolean dozing = uiState == UI_STATE_AOD || uiState == UI_STATE_PANORAMIC_AOD;
        boolean partialAod = uiState == UI_STATE_AOD;
        PixelClockPresentationModel.Scene scene = sceneForClockSize(clockSizeState);

        if (partialAod) {
            // Pixel syncHost first forces requested LARGE for partial AOD; the presentation model
            // then derives visual SMALL when notification/media content is actually present.
            scene = PixelClockPresentationModel.Scene.LARGE;
        } else if (uiState == UI_STATE_PANORAMIC_AOD && scene == null) {
            scene = lastLockscreenScene != null
                    ? lastLockscreenScene : PixelClockPresentationModel.Scene.LARGE;
        }

        if (scene == null) {
            return Mapping.hold();
        }
        PixelClockPresentationModel.AodContent presentationContent =
                uiState == UI_STATE_PANORAMIC_AOD
                        ? PixelClockPresentationModel.AodContent.none() : safeContent;
        return Mapping.present(new PixelClockPresentationModel(
                scene, dozing, partialAod, presentationContent), animate);
    }

    static Mapping forcedLockscreenEntry(Integer clockSizeState, boolean animate,
            PixelClockPresentationModel.AodContent content) {
        PixelClockPresentationModel.Scene scene = sceneForClockSize(clockSizeState);
        return scene == null
                ? Mapping.hold()
                : Mapping.present(new PixelClockPresentationModel(
                        scene, false, false, content), animate);
    }

    /**
     * Compatibility overload for older callers. Interactive/keyguard/module policy do not alter
     * ClockPlugin's presentation mapping in the Pixel reference path.
     */
    static Mapping map(Integer uiState, Integer clockSizeState, boolean uiStateAnimating,
            boolean interactive, boolean keyguardShowing, boolean moduleAodAllowed,
            boolean animate, PixelClockPresentationModel.AodContent content) {
        return mapReference(uiState, clockSizeState, null, animate, content);
    }

    static Integer resolveEffectiveLockscreenClockSizeState(
            Integer uiState, Integer clockSizeState, boolean visibleLockscreenContent) {
        if (!visibleLockscreenContent || uiState == null) {
            return clockSizeState;
        }
        if (uiState != UI_STATE_KEYGUARD && uiState != UI_STATE_UNLOCKED) {
            return clockSizeState;
        }
        if (clockSizeState == null || clockSizeState == CLOCK_SIZE_LARGE) {
            return CLOCK_SIZE_SMALL;
        }
        return clockSizeState;
    }

    static PixelClockPresentationModel.Scene sceneForClockSize(Integer clockSizeState) {
        if (clockSizeState == null) {
            return null;
        }
        switch (clockSizeState) {
            case CLOCK_SIZE_SMALL:
                return PixelClockPresentationModel.Scene.SMALL;
            case CLOCK_SIZE_LARGE:
                return PixelClockPresentationModel.Scene.LARGE;
            case CLOCK_SIZE_IMMERSED:
                return PixelClockPresentationModel.Scene.IMMERSED;
            default:
                return null;
        }
    }
}
