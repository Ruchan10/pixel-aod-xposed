package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class PixelClockPluginPresentationMapperTest {
    @Test
    public void lockscreenLargeMapsToLargeWithoutAodFlags() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.map(2, 1, true,
                        PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPluginPresentationMapper.Action.PRESENT, mapping.action());
        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                mapping.presentation().requestedScene());
        assertFalse(mapping.presentation().dozing());
        assertFalse(mapping.presentation().partialAod());
    }

    @Test
    public void lockscreenSmallMapsToSmall() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.map(2, 0, false,
                        PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPresentationModel.Scene.SMALL,
                mapping.presentation().requestedScene());
        assertFalse(mapping.presentation().dozing());
    }

    @Test
    public void lockscreenImmersedMapsToImmersedWithoutAodScene() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.map(2, 2, true,
                        PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPresentationModel.Scene.IMMERSED,
                mapping.presentation().requestedScene());
        assertFalse(mapping.presentation().dozing());
        assertFalse(mapping.presentation().partialAod());
    }

    @Test
    public void forcedLockscreenEntryPresentsKnownVendorSizeEvenWhenUiStateIsTransient() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.forcedLockscreenEntry(1, true,
                        PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPluginPresentationMapper.Action.PRESENT, mapping.action());
        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                mapping.presentation().visualScene());
        assertFalse(mapping.presentation().dozing());
        assertFalse(mapping.presentation().partialAod());
        assertTrue(mapping.animate());
    }

    @Test
    public void forcedLockscreenEntryHoldsUnknownVendorSize() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.forcedLockscreenEntry(99, false,
                        PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPluginPresentationMapper.Action.HOLD, mapping.action());
        assertNull(mapping.presentation());
    }

    @Test
    public void panoramicAodLargeUsesLargeSceneAndNoPartialContent() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.map(5, 1, true,
                        PixelClockPresentationModel.AodContent.none());

        assertEquals(PixelClockPluginPresentationMapper.Action.PRESENT, mapping.action());
        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                mapping.presentation().requestedScene());
        assertTrue(mapping.presentation().dozing());
        assertFalse(mapping.presentation().partialAod());
        assertFalse(mapping.presentation().showsPartialContent());
    }

    @Test
    public void partialAodCarriesContentAndLetsModelSelectSmallVisualScene() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.map(3, 1, true,
                        PixelClockPresentationModel.AodContent.notifications(2));

        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                mapping.presentation().requestedScene());
        assertEquals(PixelClockPresentationModel.Scene.SMALL,
                mapping.presentation().visualScene());
        assertTrue(mapping.presentation().dozing());
        assertTrue(mapping.presentation().partialAod());
        assertEquals(PixelClockPresentationModel.AodContent.Kind.NOTIFICATIONS,
                mapping.presentation().content().kind());
    }

    @Test
    public void zeroAndMissingStatesHoldButEveryNonZeroStateWithKnownScenePresents() {
        PixelClockPluginPresentationMapper.Mapping zero =
                PixelClockPluginPresentationMapper.map(0, 1, true,
                        PixelClockPresentationModel.AodContent.none());
        assertEquals(PixelClockPluginPresentationMapper.Action.HOLD, zero.action());
        assertNull(zero.presentation());

        PixelClockPluginPresentationMapper.Mapping missingState =
                PixelClockPluginPresentationMapper.map(null, 1, true,
                        PixelClockPresentationModel.AodContent.none());
        assertEquals(PixelClockPluginPresentationMapper.Action.HOLD, missingState.action());
        assertNull(missingState.presentation());

        PixelClockPluginPresentationMapper.Mapping transientUnlocked =
                PixelClockPluginPresentationMapper.map(1, 0, true,
                        PixelClockPresentationModel.AodContent.notifications(2));
        assertEquals(PixelClockPluginPresentationMapper.Action.PRESENT,
                transientUnlocked.action());
        assertEquals(PixelClockPresentationModel.Scene.SMALL,
                transientUnlocked.presentation().visualScene());
        assertFalse(transientUnlocked.presentation().dozing());

        PixelClockPluginPresentationMapper.Mapping nonStandardNonZero =
                PixelClockPluginPresentationMapper.map(99, 1, true,
                        PixelClockPresentationModel.AodContent.none());
        assertEquals(PixelClockPluginPresentationMapper.Action.PRESENT,
                nonStandardNonZero.action());
        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                nonStandardNonZero.presentation().visualScene());

        PixelClockPluginPresentationMapper.Mapping unknownSize =
                PixelClockPluginPresentationMapper.map(2, 99, true,
                        PixelClockPresentationModel.AodContent.none());
        assertEquals(PixelClockPluginPresentationMapper.Action.HOLD, unknownSize.action());
        assertNull(unknownSize.presentation());
    }

    @Test
    public void panoramicAodFallsBackToLastLockscreenSceneOnPanoramicAod() {
        PixelClockPluginPresentationMapper.Mapping mapping =
                PixelClockPluginPresentationMapper.mapReference(5, null,
                        PixelClockPresentationModel.Scene.SMALL, true,
                        PixelClockPresentationModel.AodContent.notifications(4));

        assertEquals(PixelClockPluginPresentationMapper.Action.PRESENT, mapping.action());
        assertEquals(PixelClockPresentationModel.Scene.SMALL,
                mapping.presentation().visualScene());
        assertTrue(mapping.presentation().dozing());
        assertFalse(mapping.presentation().partialAod());
        assertEquals(PixelClockPresentationModel.AodContent.Kind.NONE,
                mapping.presentation().content().kind());
    }

    @Test
    public void visibleLockscreenContentForcesCompactSizeWhenVendorKeepsLarge() {
        assertEquals(Integer.valueOf(PixelClockPluginPresentationMapper.CLOCK_SIZE_SMALL),
                PixelClockPluginPresentationMapper.resolveEffectiveLockscreenClockSizeState(
                        PixelClockPluginPresentationMapper.UI_STATE_KEYGUARD,
                        PixelClockPluginPresentationMapper.CLOCK_SIZE_LARGE,
                        true));
        assertEquals(Integer.valueOf(PixelClockPluginPresentationMapper.CLOCK_SIZE_LARGE),
                PixelClockPluginPresentationMapper.resolveEffectiveLockscreenClockSizeState(
                        PixelClockPluginPresentationMapper.UI_STATE_KEYGUARD,
                        PixelClockPluginPresentationMapper.CLOCK_SIZE_LARGE,
                        false));
        assertEquals(Integer.valueOf(PixelClockPluginPresentationMapper.CLOCK_SIZE_LARGE),
                PixelClockPluginPresentationMapper.resolveEffectiveLockscreenClockSizeState(
                        PixelClockPluginPresentationMapper.UI_STATE_AOD,
                        PixelClockPluginPresentationMapper.CLOCK_SIZE_LARGE,
                        true));
        assertEquals(Integer.valueOf(PixelClockPluginPresentationMapper.CLOCK_SIZE_IMMERSED),
                PixelClockPluginPresentationMapper.resolveEffectiveLockscreenClockSizeState(
                        PixelClockPluginPresentationMapper.UI_STATE_KEYGUARD,
                        PixelClockPluginPresentationMapper.CLOCK_SIZE_IMMERSED,
                        true));
    }

    @Test
    public void newModelHasOnlyTheThreeVisualScenes() {
        assertEquals(3, PixelClockPresentationModel.Scene.values().length);
        assertEquals(PixelClockPresentationModel.Scene.LARGE,
                PixelClockPresentationModel.Scene.valueOf("LARGE"));
        assertEquals(PixelClockPresentationModel.Scene.SMALL,
                PixelClockPresentationModel.Scene.valueOf("SMALL"));
        assertEquals(PixelClockPresentationModel.Scene.IMMERSED,
                PixelClockPresentationModel.Scene.valueOf("IMMERSED"));
    }
}
