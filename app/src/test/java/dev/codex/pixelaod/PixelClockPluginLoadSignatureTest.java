package dev.codex.pixelaod;

import android.os.Bundle;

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

    @SuppressWarnings("unused")
    private static final class FakeKeyguardPlugin {
        void setUp(int userId, int scope) {
        }

        void setUp(int scope) {
        }

        Bundle sendCommand(String command, Bundle bundle) {
            return null;
        }

        Bundle sendCommand(String command) {
            return null;
        }

        static void reload$default(FakeKeyguardPlugin plugin, int userId) {
        }

        void reload$default(int userId) {
        }

        void release() {
        }

        void release(int reason) {
        }
    }

    private static final class FakeStaticReleaseKeyguardPlugin {
        static void release() {
        }
    }

    @Test
    public void matchesColorOs17KeyguardPluginSignatures() throws Exception {
        Method setUpTwoArg = FakeKeyguardPlugin.class.getDeclaredMethod("setUp", int.class, int.class);
        Method setUpOneArg = FakeKeyguardPlugin.class.getDeclaredMethod("setUp", int.class);
        Method sendCmdTwoArg = FakeKeyguardPlugin.class.getDeclaredMethod(
                "sendCommand", String.class, Bundle.class);
        Method sendCmdOneArg = FakeKeyguardPlugin.class.getDeclaredMethod("sendCommand", String.class);
        Method reloadStatic = FakeKeyguardPlugin.class.getDeclaredMethod(
                "reload$default", FakeKeyguardPlugin.class, int.class);
        Method reloadInstance = FakeKeyguardPlugin.class.getDeclaredMethod("reload$default", int.class);
        Method releaseZeroArg = FakeKeyguardPlugin.class.getDeclaredMethod("release");
        Method releaseOneArg = FakeKeyguardPlugin.class.getDeclaredMethod("release", int.class);
        Method releaseStatic = FakeStaticReleaseKeyguardPlugin.class.getDeclaredMethod("release");

        assertTrue(PixelClockPluginHostController.matchesKeyguardPluginSetUpSignature(setUpTwoArg));
        assertFalse(PixelClockPluginHostController.matchesKeyguardPluginSetUpSignature(setUpOneArg));
        assertTrue(PixelClockPluginHostController.matchesKeyguardPluginSendCommandSignature(sendCmdTwoArg));
        assertFalse(PixelClockPluginHostController.matchesKeyguardPluginSendCommandSignature(sendCmdOneArg));
        assertTrue(PixelClockPluginHostController.matchesKeyguardPluginReloadSignature(
                reloadStatic, FakeKeyguardPlugin.class));
        assertFalse(PixelClockPluginHostController.matchesKeyguardPluginReloadSignature(
                reloadInstance, FakeKeyguardPlugin.class));
        assertTrue(PixelClockPluginHostController.matchesKeyguardPluginReleaseSignature(releaseZeroArg));
        assertFalse(PixelClockPluginHostController.matchesKeyguardPluginReleaseSignature(releaseOneArg));
        assertFalse(PixelClockPluginHostController.matchesKeyguardPluginReleaseSignature(releaseStatic));
    }
}
