package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockAodContentMotionPolicyTest {
    @Test
    public void partialAodEntrySnapsContentGeometryAndAnimatesAlphaOnly() {
        assertFalse(PixelClockAodContentMotionPolicy.preserveCurrentPosition(true, true));
        assertFalse(PixelClockAodContentMotionPolicy.animateTranslation());
    }

    @Test
    public void animatedExitKeepsExistingContentPositionWhileFadingOut() {
        assertTrue(PixelClockAodContentMotionPolicy.preserveCurrentPosition(false, true));
        assertFalse(PixelClockAodContentMotionPolicy.animateTranslation());
    }

    @Test
    public void nonAnimatedTargetCanSnapDirectlyToItsRequestedGeometry() {
        assertFalse(PixelClockAodContentMotionPolicy.preserveCurrentPosition(false, false));
    }
}
