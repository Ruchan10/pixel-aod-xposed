package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelAodFeatureFlagsTest {
    @Test
    public void onlyExplicitLegacyValueSelectsRollbackUdfpsRenderer() {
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
    public void startupUdfpsRendererAndAccessorStayConsistent() {
        PixelAodFeatureFlags.UdfpsRenderer startup = PixelAodFeatureFlags.startupUdfpsRenderer();
        assertTrue(startup == PixelAodFeatureFlags.UdfpsRenderer.PRIMARY
                || startup == PixelAodFeatureFlags.UdfpsRenderer.LEGACY);
        assertEquals(startup == PixelAodFeatureFlags.UdfpsRenderer.PRIMARY,
                PixelAodFeatureFlags.usePixelUdfps());
        assertFalse(PixelAodFeatureFlags.parseUdfpsRenderer("legacy")
                == PixelAodFeatureFlags.UdfpsRenderer.PRIMARY);
    }
}