package dev.codex.pixelaod;

/**
 * Pixel 2.5's special screen-off-from-unlocked AOD entry normalization.
 *
 * <p>The anti-obfuscation build resolves partial-AOD content before calling beginAodEntry().
 * When content is present it passes SMALL as the entry scene; it does not pass the raw LARGE
 * partial-AOD request and wait for visualScene() to correct it one frame later.</p>
 */
final class PixelClockAodEntryNormalizationPolicy {
    private PixelClockAodEntryNormalizationPolicy() {
    }

    static PixelClockPresentationModel normalizeUnlockedEntry(
            PixelClockPresentationModel presentation) {
        if (presentation == null || !presentation.dozing() || !presentation.partialAod()) {
            return presentation;
        }
        PixelClockPresentationModel.Scene entryScene = presentation.content().kind()
                == PixelClockPresentationModel.AodContent.Kind.NONE
                ? PixelClockPresentationModel.Scene.LARGE
                : PixelClockPresentationModel.Scene.SMALL;
        return new PixelClockPresentationModel(entryScene, true, true, presentation.content());
    }
}
