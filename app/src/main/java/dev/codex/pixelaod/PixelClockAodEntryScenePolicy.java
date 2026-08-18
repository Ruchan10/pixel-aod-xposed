package dev.codex.pixelaod;

/** Pure caller-side normalization for the Pixel partial-AOD entry transaction. */
final class PixelClockAodEntryScenePolicy {
    private PixelClockAodEntryScenePolicy() {
    }

    /**
     * Pixel resolves the partial-AOD scene from content before beginning the entry transaction.
     * A partial surface with any content is SMALL; an empty partial surface is LARGE. Panoramic
     * and ordinary lockscreen presentations retain their legitimate requested scene.
     */
    static PixelClockPresentationModel.Scene normalizeRequestedScene(
            PixelClockPresentationModel.Scene requestedScene,
            boolean partialAod,
            PixelClockPresentationModel.AodContent content) {
        PixelClockPresentationModel.Scene fallback = requestedScene == null
                ? PixelClockPresentationModel.Scene.LARGE : requestedScene;
        if (!partialAod) {
            return fallback;
        }
        PixelClockPresentationModel.AodContent safeContent = content == null
                ? PixelClockPresentationModel.AodContent.none() : content;
        return safeContent.kind() == PixelClockPresentationModel.AodContent.Kind.NONE
                ? PixelClockPresentationModel.Scene.LARGE
                : PixelClockPresentationModel.Scene.SMALL;
    }
}
