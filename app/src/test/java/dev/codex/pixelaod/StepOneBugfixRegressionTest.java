package dev.codex.pixelaod;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Regression coverage for the Step-1 bugfix pass on main. */
public final class StepOneBugfixRegressionTest {
    private static String source(String name) throws Exception {
        Path root = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("settings.gradle"))) {
            root = root.getParent();
        }
        assertNotNull("repository root", root);
        return new String(Files.readAllBytes(root.resolve(
                "app/src/main/java/dev/codex/pixelaod/" + name + ".java")),
                StandardCharsets.UTF_8);
    }

    @Test
    public void udfpsToneLookupAlwaysIncludesAndroidFrameworkMonetResources() {
        List<String> sysUiPkgs = Arrays.asList(
                PixelUdfpsDrawable.toneColorLookupPackages("com.android.systemui"));
        assertEquals(Arrays.asList("com.android.systemui", "android"), sysUiPkgs);

        List<String> modulePkgs = Arrays.asList(
                PixelUdfpsDrawable.toneColorLookupPackages("dev.codex.pixelaod"));
        assertEquals(Arrays.asList("dev.codex.pixelaod", "com.android.systemui", "android"),
                modulePkgs);
    }

    @Test
    public void weightDefaultsStayWithinSliderRangeAndMatchAndroid17FlexClockWeights() {
        assertEquals(200f, PixelAodSettingsSchema.DEFAULT_AOD_WEIGHT, 0f);
        assertEquals(500f, PixelAodSettingsSchema.DEFAULT_LOCKSCREEN_WEIGHT, 0f);
        assertTrue(PixelAodSettingsSchema.DEFAULT_AOD_WEIGHT >= 100f
                && PixelAodSettingsSchema.DEFAULT_AOD_WEIGHT <= 800f);
        assertTrue(PixelAodSettingsSchema.DEFAULT_LOCKSCREEN_WEIGHT >= 100f
                && PixelAodSettingsSchema.DEFAULT_LOCKSCREEN_WEIGHT <= 800f);
    }

    @Test
    public void pixelHostWiresWeightSettingsAndLiveRefreshFromController() throws Exception {
        String host = source("PixelClockHostView");
        assertTrue(host.contains("PixelAodSettings.KEY_LOCKSCREEN_WEIGHT"));
        assertTrue(host.contains("PixelAodSettings.KEY_AOD_WEIGHT"));
        assertTrue(host.contains("void refreshStyleFromSettings(String source)"));
        String controller = source("PixelClockPluginHostController");
        assertTrue(controller.contains("record.host.refreshStyleFromSettings("));
    }

    @Test
    public void pixelPeekAlignsWithCompact32DpContentColumnAndUsesGoogleSansFlex()
            throws Exception {
        assertEquals(16f, PixelPeekGeometryPolicy.CARD_HORIZONTAL_MARGIN_DP, 0f);
        assertEquals(32f, PixelPeekGeometryPolicy.CARD_HORIZONTAL_MARGIN_DP
                + PixelPeekGeometryPolicy.CARD_HORIZONTAL_PADDING_DP, 0f);
        String peek = source("PixelPeekNotificationView");
        assertTrue(peek.contains("PixelClockFontLoader.buildCustomFont"));
        assertTrue(peek.contains("PixelDesignMetricsPolicy.toPixels"));
    }
}
