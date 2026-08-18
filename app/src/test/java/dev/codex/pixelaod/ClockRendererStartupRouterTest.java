package dev.codex.pixelaod;

import android.content.Context;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class ClockRendererStartupRouterTest {
    @Test
    public void legacyModeInstallsOnlyTheLegacyPrimaryOwner() {
        Probe probe = new Probe();

        ClockRendererStartupRouter.install(
                ClockRendererPolicy.parse(ClockRendererPolicy.VALUE_LEGACY),
                null,
                null,
                probe);

        assertEquals(1, probe.legacyInstallations);
        assertEquals(0, probe.pixelInstallations);
    }

    @Test
    public void pixelModeInstallsOnlyThePixelPrimaryOwner() {
        Probe probe = new Probe();

        ClockRendererStartupRouter.install(
                ClockRendererPolicy.parse(ClockRendererPolicy.VALUE_PRIMARY),
                null,
                null,
                probe);

        assertEquals(0, probe.legacyInstallations);
        assertEquals(1, probe.pixelInstallations);
    }

    @Test
    public void nullPolicyUsesTheCutoverPixelOwner() {
        Probe probe = new Probe();

        ClockRendererStartupRouter.install(null, null, null, probe);

        assertEquals(0, probe.legacyInstallations);
        assertEquals(1, probe.pixelInstallations);
    }

    private static final class Probe implements ClockRendererStartupRouter.Installer {
        int legacyInstallations;
        int pixelInstallations;

        @Override
        public void installLegacy(Context context, ClassLoader classLoader) {
            legacyInstallations++;
        }

        @Override
        public void installPixel(Context context, ClassLoader classLoader) {
            pixelInstallations++;
        }
    }
}
