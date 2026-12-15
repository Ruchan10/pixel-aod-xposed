package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelLockIconPolicyTest {
    @Test
    public void mapsColorOsLockAndFaceStatesToPixelIconStates() {
        assertEquals(PixelLockIconPolicy.IconState.LOCKED,
                PixelLockIconPolicy.mapOplusState(PixelLockIconPolicy.OPLUS_STATE_LOCKED));
        assertEquals(PixelLockIconPolicy.IconState.UNLOCKED,
                PixelLockIconPolicy.mapOplusState(PixelLockIconPolicy.OPLUS_STATE_UNLOCKED));
        assertEquals(PixelLockIconPolicy.IconState.SCANNING,
                PixelLockIconPolicy.mapOplusState(PixelLockIconPolicy.OPLUS_STATE_SCANNING));
        assertEquals(PixelLockIconPolicy.IconState.FAILED,
                PixelLockIconPolicy.mapOplusState(PixelLockIconPolicy.OPLUS_STATE_FAILED));
        assertEquals(PixelLockIconPolicy.IconState.LOCKED,
                PixelLockIconPolicy.mapOplusState(99));
    }

    @Test
    public void resolvesWallpaperPolarityColorAndShadow() {
        assertEquals(PixelLockIconPolicy.DARK_WALLPAPER_ICON_COLOR,
                PixelLockIconPolicy.resolveIconColor(false));
        assertTrue(PixelLockIconPolicy.shouldDrawDropShadow(false));

        assertEquals(PixelLockIconPolicy.LIGHT_WALLPAPER_ICON_COLOR,
                PixelLockIconPolicy.resolveIconColor(true));
        assertFalse(PixelLockIconPolicy.shouldDrawDropShadow(true));
    }

    @Test
    public void preservesEqualCutoutToLockToSmallClockSpacingOnOnePlus12() {
        float glyphPx = PixelLockIconPolicy.resolveGlyphSizePx(1440, 1440);
        assertEquals(83.75f, glyphPx, 0.5f);

        // OnePlus 12 (1440x3168): camera hole bottom=121, OplusLockIconView y=144..304 (center 224).
        float lockTopPx = 224f - glyphPx * 0.5f;
        float lockBottomPx = 224f + glyphPx * 0.5f;
        float cutoutToLockGapPx = lockTopPx - 121f;

        // Small clock moved +11 dp below previous 285 px ink top -> ~327 px.
        float dpPx = PixelDesignMetricsPolicy.pixelsPerDesignDp(1440, 1440);
        float smallClockTopPx = 285f + (PixelClockGeometryPolicy.LS_SMALL.topDp - 6f) * dpPx;
        float lockToClockGapPx = smallClockTopPx - lockBottomPx;

        assertEquals(cutoutToLockGapPx, lockToClockGapPx, 2.5f);
    }
}
