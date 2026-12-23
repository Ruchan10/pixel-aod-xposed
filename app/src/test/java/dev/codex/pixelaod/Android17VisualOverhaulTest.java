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
        float lsDateTop = lsBaseWidth * 1.84f + height * ls.topRatio;
        float lsDateBottom = lsDateTop + 24f * dpPx;

        float aodBaseWidth = width * aod.baseWidthRatio;
        float aodCenteredShift = ((1f - aod.scale) * (1.82f * aodBaseWidth) / 2f);
        float aodClockTop = aodCenteredShift + height * aod.topRatio + aod.topDp * dpPx;
        float aodClockVisualBottom = aodClockTop + 1.64f * aodBaseWidth * aod.scale;
        float aodDateTop = aodBaseWidth * 1.84f * aod.scale + aodCenteredShift
                + height * aod.topRatio;
        float aodContextualBottom = aodDateTop + (24f + 6f + 18f) * dpPx;

        assertTrue("AOD Large top must converge downward toward center",
                aodClockTop > lsClockTop + 40f);
        assertTrue("AOD Large bottom must converge upward toward center",
                aodClockVisualBottom < lsClockVisualBottom - 30f);
        assertTrue("LS Large date row must clear OnePlus 12 UDFPS sensor",
                lsDateBottom + 12f * dpPx < op12UdfpsTopPx);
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
        assertTrue(host.contains("PixelCompactClockAnchorPolicy.resolveProportionalLinePositions"));
        assertTrue(host.contains("PixelClockFontPolicy.glyphFontFeatureSettings"));
        assertTrue(host.contains("compactClockLeadingInkInset"));
        assertTrue(host.contains("iconView.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)"));
        assertTrue(host.contains("setMonetColors(tone90, tone90)"));

        String runtime = source("PixelClockRomTextAnimatorRuntime");
        assertTrue(runtime.contains("Paint.Align.LEFT"));
    }

    @Test
    public void largeDigitCellWidthCentersColumnsAndPreservesMinimumGapAcrossDigitPairs() {
        // 12:24 style proportional ink widths on 1080px display: [1]=171, [2]=249, [4]=279
        float cell1224 = PixelClockGeometryPolicy.resolveLargeDigitCellWidth(
                279f, 171f + 249f, 249f + 279f, 15f);
        assertEquals(279f, cell1224, 0.5f);

        // 11:11 narrow pairs preserve the 15px minimum inter-digit gap
        float cell1111 = PixelClockGeometryPolicy.resolveLargeDigitCellWidth(
                171f, 342f, 342f, 15f);
        assertEquals(186f, cell1111, 0.001f);

        // 44:44 wide pairs expand cell width so wide glyphs never touch
        float cell4444 = PixelClockGeometryPolicy.resolveLargeDigitCellWidth(
                279f, 558f, 558f, 15f);
        assertEquals(294f, cell4444, 0.001f);
    }

    @Test
    public void hostWiresFidgetHapticsBuiltInCalendarGlyphAndNotificationOverflowSetting()
            throws Exception {
        String host = source("PixelClockHostView");
        assertTrue(host.contains("triggerLargeClockFidget()"));
        assertTrue(host.contains("PRIMITIVE_THUD"));
        assertTrue(host.contains("KEY_NOTIFICATION_OVERFLOW_STYLE"));
        assertTrue(host.contains("resolveLargeDigitCellWidth"));

        String clockView = source("PixelAodClockView");
        assertTrue(clockView.contains("new GoogleCalendarIconDrawable(color)"));
    }

    @Test
    public void hostWiresChargeBreathingInlineAlarmEtaAndTransitionTitleClone() throws Exception {
        String host = source("PixelClockHostView");
        assertTrue(host.contains("triggerChargeClockAnimation()"));
        assertTrue(host.contains("PixelClockFontPolicy.CHARGE_HALF_DURATION_MS"));
        assertTrue(host.contains("PixelNextAlarmPolicy.createDrawable"));
        assertTrue(host.contains("PixelNextAlarmPolicy.ACTION_NEXT_ALARM_CLOCK_CHANGED"));
        assertTrue(host.contains("computeChargeTimeRemaining()"));
        assertTrue(host.contains("PixelBatteryStatusPolicy.EXTRA_CHARGING_STATUS"));

        String transition = source("PixelClockSizeTransitionLayer");
        assertTrue(transition.contains("contextualTitleView = createInformationClone"));
        assertTrue(transition.contains("applyInfoFrame(contextualTitleView"));
    }
}
