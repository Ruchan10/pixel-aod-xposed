package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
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
    public void resolvesAuthenticSystemUiGoogleVectorsForAllStates() {
        PixelLockIconPolicy.VectorSpec locked =
                PixelLockIconPolicy.resolveVectorSpec(PixelLockIconPolicy.IconState.LOCKED);
        assertTrue(locked.evenOddFill);
        assertEquals(1, locked.pathData.length);
        assertEquals(PixelLockIconPolicy.PATH_LOCK_LOCKED, locked.pathData[0]);

        PixelLockIconPolicy.VectorSpec scanning =
                PixelLockIconPolicy.resolveVectorSpec(PixelLockIconPolicy.IconState.SCANNING);
        assertFalse(scanning.evenOddFill);
        assertEquals(1, scanning.pathData.length);
        assertEquals(PixelLockIconPolicy.PATH_FACE_SCANNING, scanning.pathData[0]);

        PixelLockIconPolicy.VectorSpec unlocked =
                PixelLockIconPolicy.resolveVectorSpec(PixelLockIconPolicy.IconState.UNLOCKED);
        assertFalse(unlocked.evenOddFill);
        assertEquals(1, unlocked.pathData.length);
        assertEquals(PixelLockIconPolicy.PATH_FACE_SUCCESS, unlocked.pathData[0]);

        PixelLockIconPolicy.VectorSpec failed =
                PixelLockIconPolicy.resolveVectorSpec(PixelLockIconPolicy.IconState.FAILED);
        assertFalse(failed.evenOddFill);
        assertEquals(3, failed.pathData.length);
        for (String path : failed.pathData) {
            assertNotNull(path);
            assertFalse(path.isEmpty());
        }
    }

    @Test
    public void matchesFaceUnlockImageViewAnimationTimings() {
        assertEquals(1000L, PixelLockIconPolicy.SCANNING_PULSE_DURATION_MS);
        assertEquals(1.2f, PixelLockIconPolicy.SCANNING_PULSE_PEAK_SCALE, 0.001f);
        assertEquals(800L, PixelLockIconPolicy.SUCCESS_FLIP_DURATION_MS);
        assertEquals(360f, PixelLockIconPolicy.SUCCESS_FLIP_DEGREES, 0.001f);
        assertEquals(500L, PixelLockIconPolicy.FAILURE_SHAKE_DURATION_MS);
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
        assertEquals(91.4f, glyphPx, 0.5f);

        // OnePlus 12 (1440x3168): camera hole bottom=121, OplusLockIconView y=144..304 (center 224).
        // 24dp Material icon occupies 20/24..21/24 of viewport (~76..80px visible ink height).
        float visibleInkPx = glyphPx * (21f / 24f);
        float lockTopPx = 224f - visibleInkPx * 0.5f;
        float lockBottomPx = 224f + visibleInkPx * 0.5f;
        float cutoutToLockGapPx = lockTopPx - 121f;

        // Small clock moved +11 dp below previous 285 px ink top -> ~327 px.
        float dpPx = PixelDesignMetricsPolicy.pixelsPerDesignDp(1440, 1440);
        float smallClockTopPx = 285f + (PixelClockGeometryPolicy.LS_SMALL.topDp - 6f) * dpPx;
        float lockToClockGapPx = smallClockTopPx - lockBottomPx;

        assertEquals(cutoutToLockGapPx, lockToClockGapPx, 1.5f);
    }
}
