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
        assertTrue(controller.contains("ensureAmbientClockVisibleForPeek"));
        assertTrue(controller.contains("extendPowerSavingNotificationAod"));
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
        assertTrue(zhStrings.contains("右上角"));
        assertTrue(enStrings.contains("top-right"));
    }

    @Test
    public void settingsUiPolishWiresTopRightRestartFadeThroughTabsAndSpringDock() throws Exception {
        String designSystem = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelAodDesignSystem.kt");
        assertTrue(designSystem.contains("28.dp"));
        assertTrue(designSystem.contains("dockIndicatorOffset"));
        assertTrue(designSystem.contains("collectIsPressedAsState"));
        assertTrue(designSystem.contains("spring(dampingRatio = 0.82f, stiffness = 480f)"));

        String settingsActivity = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/SettingsActivity.kt");
        assertTrue(settingsActivity.contains("ClockStyleDialog"));
        assertTrue(settingsActivity.contains("PeekStyleDialog"));
        assertTrue(settingsActivity.contains("AnimatedContent("));
        assertTrue(settingsActivity.contains("actionIcon = Icons.Outlined.RestartAlt"));
        assertTrue(settingsActivity.contains("scaleIn("));
        assertTrue(settingsActivity.contains("SystemAnimationScalePolicy.animationsEnabled()"));
        assertTrue(settingsActivity.contains("SizeTransform(clip = false)"));
        assertFalse(settingsActivity.contains("FloatingActionButton"));
    }

    @Test
    public void subpagesOmitTopRightResetAndSystemPageWiresAboutAndUpdates() throws Exception {
        String settingsActivity = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/SettingsActivity.kt");
        assertFalse(settingsActivity.contains("pendingResetPage"));
        assertFalse(settingsActivity.contains("resetPageActionLabel"));
        String restartNeedle = "actionIcon = Icons.Outlined.RestartAlt";
        int restartActionCount = settingsActivity.split(restartNeedle, -1).length - 1;
        assertEquals(1, restartActionCount);
        assertTrue(settingsActivity.contains("Icons.Outlined.SettingsBackupRestore"));
        assertTrue(settingsActivity.contains("R.string.section_about"));
        assertTrue(settingsActivity.contains("ModuleUpdatePolicy.REPO_URL"));
        assertTrue(settingsActivity.contains("ModuleUpdatePolicy.checkForUpdates"));

        String manifest = readRepoFile("app/src/main/AndroidManifest.xml");
        assertTrue(manifest.contains("android.permission.INTERNET"));

        String host = readRepoFile(
                "app/src/main/java/dev/codex/pixelaod/PixelClockHostView.java");
        assertTrue(host.contains("PixelClockMonetColorPolicy.resolveClockMonetTone90"));
        assertTrue(host.contains("WallpaperManager.FLAG_LOCK"));
        assertTrue(host.contains("NOTIFICATION_OVERFLOW_DOT_SIZE_DP"));
        assertTrue(host.contains("GradientDrawable.OVAL"));
    }
}
