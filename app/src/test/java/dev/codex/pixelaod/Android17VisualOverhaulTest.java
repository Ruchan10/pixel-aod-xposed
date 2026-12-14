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

/**
 * Verifies Android 17 native Pixel AOD visual parity invariants and
 * flagship OnePlus 12 (1440x3168, UDFPS y=2193..2513) non-collision guarantees.
 */
public final class Android17VisualOverhaulTest {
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
    public void dndPolicyActivatesForAllNonZeroZenModes() {
        assertFalse(PixelDndIconPolicy.isDndActive(0));
        assertTrue(PixelDndIconPolicy.isDndActive(1));
        assertTrue(PixelDndIconPolicy.isDndActive(2));
        assertTrue(PixelDndIconPolicy.isDndActive(3));
        assertEquals(17f, PixelDndIconPolicy.ICON_SIZE_DP, 0f);
        assertEquals(6f, PixelDndIconPolicy.ICON_END_GAP_DP, 0f);
    }

    @Test
    public void largeClockConvergesInwardOnAodAndClearsOnePlus12HighUdfpsSensor() {
        float width = 1440f;
        float height = 3168f;
        float op12UdfpsTopPx = 2193f;
        float dpPx = PixelDesignMetricsPolicy.pixelsPerDesignDp(1440, 1440);

        PixelClockGeometryPolicy.SurfaceTarget ls = PixelClockGeometryPolicy.LS_LARGE;
        PixelClockGeometryPolicy.SurfaceTarget aod = PixelClockGeometryPolicy.AOD_LARGE;

        float lsBaseWidth = width * ls.baseWidthRatio;
        float lsClockTop = height * ls.topRatio + ls.topDp * dpPx;
        float lsClockVisualBottom = lsClockTop + 1.64f * lsBaseWidth * ls.scale;
        float lsDateTop = lsBaseWidth * 1.80f + height * ls.topRatio;
        float lsDateBottom = lsDateTop + 24f * dpPx;

        float aodBaseWidth = width * aod.baseWidthRatio;
        float aodCenteredShift = ((1f - aod.scale) * (1.82f * aodBaseWidth) / 2f);
        float aodClockTop = aodCenteredShift + height * aod.topRatio + aod.topDp * dpPx;
        float aodClockVisualBottom = aodClockTop + 1.64f * aodBaseWidth * aod.scale;
        float aodDateTop = aodBaseWidth * 1.80f * aod.scale + aodCenteredShift
                + height * aod.topRatio;
        float aodContextualBottom = aodDateTop + (24f + 6f + 18f) * dpPx;

        assertTrue("AOD Large top must converge downward toward center",
                aodClockTop > lsClockTop + 40f);
        assertTrue("AOD Large bottom must converge upward toward center",
                aodClockVisualBottom < lsClockVisualBottom - 30f);
        assertTrue("LS Large date row must clear OnePlus 12 UDFPS sensor",
                lsDateBottom + 16f * dpPx < op12UdfpsTopPx);
        assertTrue("AOD Large date + contextual row must clear OnePlus 12 UDFPS sensor",
                aodContextualBottom + 10f * dpPx < op12UdfpsTopPx);
    }

    @Test
    public void hostWiresAndroid17DndIconTone90MonetAdjacentSmartspaceAndWhiteSecondaryHierarchy()
            throws Exception {
        String host = source("PixelClockHostView");
        assertTrue(host.contains("PixelDndIconPolicy.createDrawable"));
        assertTrue(host.contains("PixelDndIconPolicy.ACTION_INTERRUPTION_FILTER_CHANGED"));
        assertTrue(host.contains("PresentationLayoutDirectionPolicy.adjacentCompactInformationStart"));
        assertTrue(host.contains("iconView.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)"));
        assertTrue(host.contains("setMonetColors(tone90, tone90)"));

        String runtime = source("PixelClockRomTextAnimatorRuntime");
        assertTrue(runtime.contains("Paint.Align.LEFT"));
    }
}
