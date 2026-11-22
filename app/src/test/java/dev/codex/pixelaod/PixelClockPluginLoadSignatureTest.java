package dev.codex.pixelaod;

import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelClockPluginLoadSignatureTest {
    @SuppressWarnings("unused")
    private static final class FakeClockPlugin {
        boolean loadPluginReal(String logicalPackage) {
            return true;
        }

        boolean loadPluginReal(String logicalPackage, int displayId) {
            return true;
        }

        boolean loadPluginReal(String logicalPackage, boolean force, Object extras) {
            return true;
        }

        boolean loadPluginReal(int displayId) {
            return false;
        }

        boolean loadPluginReal() {
            return false;
        }

        boolean otherMethod(String logicalPackage) {
            return false;
        }
    }

    @Test
    public void matchesSingleAndMultiArgLeadingStringLoadPluginReal() throws Exception {
        Method oneArg = FakeClockPlugin.class.getDeclaredMethod("loadPluginReal", String.class);
        Method twoArg = FakeClockPlugin.class.getDeclaredMethod(
                "loadPluginReal", String.class, int.class);
        Method threeArg = FakeClockPlugin.class.getDeclaredMethod(
                "loadPluginReal", String.class, boolean.class, Object.class);
        Method intOnly = FakeClockPlugin.class.getDeclaredMethod("loadPluginReal", int.class);
        Method zeroArg = FakeClockPlugin.class.getDeclaredMethod("loadPluginReal");
        Method unrelated = FakeClockPlugin.class.getDeclaredMethod("otherMethod", String.class);

        assertTrue(PixelClockPluginHostController.matchesLoadPluginRealSignature(oneArg));
        assertTrue(PixelClockPluginHostController.matchesLoadPluginRealSignature(twoArg));
        assertTrue(PixelClockPluginHostController.matchesLoadPluginRealSignature(threeArg));
        assertFalse(PixelClockPluginHostController.matchesLoadPluginRealSignature(intOnly));
        assertFalse(PixelClockPluginHostController.matchesLoadPluginRealSignature(zeroArg));
        assertFalse(PixelClockPluginHostController.matchesLoadPluginRealSignature(unrelated));
        assertFalse(PixelClockPluginHostController.matchesLoadPluginRealSignature(null));
    }

    @Test
    public void recognizesBigClockLogicalPackageAcrossArities() {
        assertTrue(PixelClockPluginHostController.isBigClockLoad(
                new Object[]{"com.oplus.keyguard.clock.big"}));
        assertTrue(PixelClockPluginHostController.isBigClockLoad(
                new Object[]{"com.oplus.keyguard.clock.big", 0}));
        assertTrue(PixelClockPluginHostController.isBigClockLoad(
                new Object[]{"com.oplus.keyguard.clock.big", true, "extra"}));
        assertFalse(PixelClockPluginHostController.isBigClockLoad(
                new Object[]{"com.oplus.keyguard.clock.other"}));
        assertFalse(PixelClockPluginHostController.isBigClockLoad(new Object[0]));
        assertFalse(PixelClockPluginHostController.isBigClockLoad(null));
    }
}
