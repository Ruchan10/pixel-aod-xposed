package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelAodFeatureFlagsTest {
    @Test
    public void onlyExplicitLegacyValueSelectsRollbackRenderer() {
        assertEquals(PixelAodFeatureFlags.UdfpsRenderer.LEGACY,
                PixelAodFeatureFlags.parseUdfpsRenderer("legacy"));
        assertEquals(PixelAodFeatureFlags.UdfpsRenderer.LEGACY,
                PixelAodFeatureFlags.parseUdfpsRenderer("LEGACY"));
        assertEquals(PixelAodFeatureFlags.UdfpsRenderer.PRIMARY,
                PixelAodFeatureFlags.parseUdfpsRenderer("primary"));
        assertEquals(PixelAodFeatureFlags.UdfpsRenderer.PRIMARY,
                PixelAodFeatureFlags.parseUdfpsRenderer("unknown"));
        assertEquals(PixelAodFeatureFlags.UdfpsRenderer.PRIMARY,
                PixelAodFeatureFlags.parseUdfpsRenderer(null));
    }

    @Test
    public void clockStartupParserDefaultsToPixelAndKeepsOwnersExclusive() {
        String[] configuredValues = {null, "", " ", "unknown", "legacy", "primary"};
        for (String configured : configuredValues) {
            ClockRendererPolicy policy = PixelAodFeatureFlags.parseClockRenderer(configured);
            assertEquals(policy.usePixelOwner(), !policy.useLegacyOwner());
            assertTrue(policy.useLegacyOwner() ^ policy.usePixelOwner());
        }

        assertEquals(ClockRendererPolicy.Mode.PRIMARY,
                PixelAodFeatureFlags.parseClockRenderer(null).mode());
        assertEquals(ClockRendererPolicy.Mode.LEGACY,
                PixelAodFeatureFlags.parseClockRenderer("legacy").mode());
        assertEquals(ClockRendererPolicy.Mode.PRIMARY,
                PixelAodFeatureFlags.parseClockRenderer("primary").mode());
    }

    @Test
    public void startupClockRendererExposesOneImmutableOwnerSelection() {
        ClockRendererPolicy startup = PixelAodFeatureFlags.startupClockRenderer();
        assertEquals(startup.usePixelOwner(), !startup.useLegacyOwner());
        assertTrue(PixelAodFeatureFlags.useLegacyClockRenderer()
                ^ PixelAodFeatureFlags.usePixelClockRenderer());
        assertFalse(PixelAodFeatureFlags.useLegacyClockRenderer()
                && PixelAodFeatureFlags.usePixelClockRenderer());
    }
}
