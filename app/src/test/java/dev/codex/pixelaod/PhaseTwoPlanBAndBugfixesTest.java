package dev.codex.pixelaod;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Regression coverage for Phase 2 bugfixes, Plan B live style toggles, and Settings UI polish. */
public final class PhaseTwoPlanBAndBugfixesTest {
    private static Path repoRoot() {
        Path root = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("settings.gradle"))) {
            root = root.getParent();
        }
        assertNotNull("repository root", root);
        return root;
    }

    private static String readRepoFile(String relativePath) throws Exception {
        return new String(Files.readAllBytes(repoRoot().resolve(relativePath)),
                StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    public void planBStyleSettingsAreLiveWithoutSystemUiRestart() {
        assertEquals(PixelAodSettingsSchema.CLOCK_STYLE_ANDROID_17,
                PixelAodSettingsSchema.stringDefault(
                        PixelAodSettingsSchema.KEY_CLOCK_STYLE, "wrong"));
        assertFalse(PixelAodSettingsSchema.requiresSystemUiRestart(
                PixelAodSettingsSchema.KEY_CLOCK_STYLE));

        assertEquals(PixelAodSettingsSchema.PEEK_STYLE_MATERIAL3,
                PixelAodSettingsSchema.stringDefault(
                        PixelAodSettingsSchema.KEY_PEEK_STYLE, "wrong"));
        assertFalse(PixelAodSettingsSchema.requiresSystemUiRestart(
                PixelAodSettingsSchema.KEY_PEEK_STYLE));
    }

    @Test
    public void peekViewLocksPaletteDisablesForceDarkAndControllerElevatesZ() throws Exception {
        String peekView = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelPeekNotificationView.java");
        assertTrue(peekView.contains("setForceDarkAllowed(false)"));
        assertTrue(peekView.contains("lockedCardColors"));
        assertTrue(peekView.contains("lockedClassicIconTint"));
        assertTrue(peekView.contains("boolean classic"));

        String controller = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelPeekNotificationController.java");
        assertTrue(controller.contains("overlay.setTranslationZ(10_000f)"));
        assertTrue(controller.contains("PixelAodSettings.isClassicPeekStyle"));
    }

    @Test
    public void forecastCopyLocaleAndDesignPxGeometryAreWired() throws Exception {
        String clockView = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelAodClockView.java");
        assertTrue(clockView.contains("SystemPresentationLocalePolicy.resolveLocale(context)"));
        assertFalse(clockView.contains("\"Tmr\""));

        String presentation = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/ContextualAtAGlancePresentation.java");
        assertTrue(presentation.contains("float textSizePx"));
        assertTrue(presentation.contains("TypedValue.COMPLEX_UNIT_PX"));

        String calendarIcon = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/ContextualAtAGlanceCalendarIcon.java");
        assertTrue(calendarIcon.contains("applyGeometryPx("));

        String host = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelClockHostView.java");
        assertTrue(host.contains("stableLargeForecastContentWidthPx = Float.NaN;"));
        assertTrue(host.contains("PixelAodSettings.isClassicClockStyle"));

        String zhStrings = readRepoFile("app/src/main/res/values/strings.xml");
        String enStrings = readRepoFile("app/src/main/res/values-en/strings.xml");
        assertTrue(zhStrings.contains("<string name=\"weather_tomorrow\">明天</string>"));
        assertTrue(enStrings.contains("<string name=\"weather_tomorrow\">Tomorrow</string>"));
        assertTrue(zhStrings.contains("左上角"));
        assertTrue(enStrings.contains("top-left"));
    }

    @Test
    public void settingsUiPolishWiresTopLeftRestartIconOnlyResetAndAnimatedPages() throws Exception {
        String designSystem = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelAodDesignSystem.kt");
        assertTrue(designSystem.contains("leadingIcon: ImageVector? = null"));
        assertTrue(designSystem.contains("28.dp"));

        String settingsActivity = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/SettingsActivity.kt");
        assertTrue(settingsActivity.contains("ClockStyleDialog"));
        assertTrue(settingsActivity.contains("PeekStyleDialog"));
        assertTrue(settingsActivity.contains("AnimatedContent("));
        assertTrue(settingsActivity.contains("leadingIcon = Icons."));
        assertFalse(settingsActivity.contains("FloatingActionButton"));
    }
}
