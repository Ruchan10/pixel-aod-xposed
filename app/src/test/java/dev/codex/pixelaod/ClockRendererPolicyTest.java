package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class ClockRendererPolicyTest {
    @Test
    public void missingBlankAndUnknownValuesDefaultToPixelAfterCutover() {
        String[] configuredValues = {null, "", "   ", "unknown", "PRIMARYX"};

        for (String configured : configuredValues) {
            ClockRendererPolicy policy = ClockRendererPolicy.parse(configured);
            assertEquals(ClockRendererPolicy.Mode.PRIMARY, policy.mode());
            assertFalse(policy.useLegacyOwner());
            assertTrue(policy.usePixelOwner());
        }
    }

    @Test
    public void storedValuesSelectExactlyOneOwner() {
        ClockRendererPolicy legacy = ClockRendererPolicy.parse(
                ClockRendererPolicy.VALUE_LEGACY);
        assertEquals("legacy", ClockRendererPolicy.VALUE_LEGACY);
        assertEquals(ClockRendererPolicy.Mode.LEGACY, legacy.mode());
        assertTrue(legacy.useLegacyOwner());
        assertFalse(legacy.usePixelOwner());

        ClockRendererPolicy pixel = ClockRendererPolicy.parse(
                ClockRendererPolicy.VALUE_PRIMARY);
        assertEquals("primary", ClockRendererPolicy.VALUE_PRIMARY);
        assertEquals(ClockRendererPolicy.Mode.PRIMARY, pixel.mode());
        assertFalse(pixel.useLegacyOwner());
        assertTrue(pixel.usePixelOwner());
    }

    @Test
    public void parserAcceptsTrimmedCaseInsensitiveStoredValues() {
        assertEquals(ClockRendererPolicy.Mode.LEGACY,
                ClockRendererPolicy.parse("  LeGaCy ").mode());
        assertEquals(ClockRendererPolicy.Mode.PRIMARY,
                ClockRendererPolicy.parse("  PRIMARY ").mode());
    }

    @Test
    public void schemaExposesPixelStartupDefaultAndExplicitLegacyRollback() {
        assertEquals("clock_renderer", PixelAodSettingsSchema.KEY_CLOCK_RENDERER);
        assertEquals("legacy", PixelAodSettingsSchema.CLOCK_RENDERER_LEGACY);
        assertEquals("primary", PixelAodSettingsSchema.CLOCK_RENDERER_PRIMARY);
        assertEquals("primary", PixelAodSettingsSchema.stringDefault(
                PixelAodSettingsSchema.KEY_CLOCK_RENDERER, "wrong"));
        assertTrue(PixelAodSettingsSchema.requiresSystemUiRestart(
                PixelAodSettingsSchema.KEY_CLOCK_RENDERER));

        assertEquals(PixelAodSettingsSchema.KEY_CLOCK_RENDERER,
                PixelAodSettings.KEY_CLOCK_RENDERER);
        assertEquals(PixelAodSettingsSchema.CLOCK_RENDERER_LEGACY,
                PixelAodSettings.CLOCK_RENDERER_LEGACY);
        assertEquals(PixelAodSettingsSchema.CLOCK_RENDERER_PRIMARY,
                PixelAodSettings.CLOCK_RENDERER_PRIMARY);
    }
}
