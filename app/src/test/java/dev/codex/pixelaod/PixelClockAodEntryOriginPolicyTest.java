package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockAodEntryOriginPolicyTest {
    @Test
    public void keyguardOrRecentLockscreenEvidenceWins() {
        assertTrue(PixelClockAodEntryOriginPolicy.isFromLockscreen(
                true, false, false, false));
        assertTrue(PixelClockAodEntryOriginPolicy.isFromLockscreen(
                false, true, false, false));
    }

    @Test
    public void visibleInteractiveLockscreenIsTheFallbackWhenKeyguardSignalIsLate() {
        assertTrue(PixelClockAodEntryOriginPolicy.isFromLockscreen(
                false, false, true, true));
    }

    @Test
    public void staleSurfaceAloneDoesNotClassifyAnUnlockedEntryAsLockscreen() {
        assertFalse(PixelClockAodEntryOriginPolicy.isFromLockscreen(
                false, false, true, false));
        assertFalse(PixelClockAodEntryOriginPolicy.isFromLockscreen(
                false, false, false, true));
    }

    @Test
    public void explicitPixelKeyguardStateArmsOriginWhenFrameworkSignalIsLate() {
        assertTrue(PixelClockAodEntryOriginPolicy.isPixelLockscreenPresentation(
                true, PixelClockPluginPresentationMapper.UI_STATE_KEYGUARD, false));
        assertTrue(PixelClockAodEntryOriginPolicy.isFromLockscreen(
                false, false, false, false, true));
    }

    @Test
    public void explicitPixelKeyguardStateDoesNotArmForNonInteractiveAod() {
        assertFalse(PixelClockAodEntryOriginPolicy.isPixelLockscreenPresentation(
                false, PixelClockPluginPresentationMapper.UI_STATE_KEYGUARD, false));
        assertFalse(PixelClockAodEntryOriginPolicy.isPixelLockscreenPresentation(
                true, PixelClockPluginPresentationMapper.UI_STATE_AOD, false));
    }

    @Test
    public void authoritativeUnlockedLatchBeatsLateKeyguardLockedSignal() {
        assertFalse(PixelClockAodEntryOriginPolicy.resolveFromLockscreen(
                Boolean.TRUE,
                true,
                false,
                false,
                false));
    }

    @Test
    public void authoritativeLockscreenLatchBeatsMissingFrameworkSignals() {
        assertTrue(PixelClockAodEntryOriginPolicy.resolveFromLockscreen(
                Boolean.FALSE,
                false,
                false,
                false,
                false));
    }

    @Test
    public void missingAuthoritativeLatchFallsBackToExistingEvidence() {
        assertTrue(PixelClockAodEntryOriginPolicy.resolveFromLockscreen(
                null,
                true,
                false,
                false,
                false));
        assertFalse(PixelClockAodEntryOriginPolicy.resolveFromLockscreen(
                null,
                false,
                false,
                false,
                false));
    }
}
