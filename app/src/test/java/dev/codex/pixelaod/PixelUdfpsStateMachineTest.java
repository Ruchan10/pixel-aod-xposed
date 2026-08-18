package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelUdfpsStateMachineTest {
    @Test
    public void followsPixelSurfaceAndPressLifecycle() {
        PixelUdfpsStateMachine machine = new PixelUdfpsStateMachine();

        assertEquals(PixelUdfpsStateMachine.Surface.HIDDEN, machine.snapshot().surface);
        assertEquals(PixelUdfpsStateMachine.Surface.AOD,
                machine.dispatch(PixelUdfpsStateMachine.Event.SHOW_AOD).surface);
        assertTrue(machine.dispatch(PixelUdfpsStateMachine.Event.TOUCH_DOWN).pressActive);
        assertFalse(machine.dispatch(PixelUdfpsStateMachine.Event.TOUCH_UP).pressActive);
        assertTrue(machine.dispatch(PixelUdfpsStateMachine.Event.SUCCESS).successActive);
        assertFalse(machine.dispatch(PixelUdfpsStateMachine.Event.FAILURE).successActive);
    }

    @Test
    public void nativeTimeoutStopsReplacementEffectsUntilNewShow() {
        PixelUdfpsStateMachine machine = new PixelUdfpsStateMachine();
        machine.dispatch(PixelUdfpsStateMachine.Event.SHOW_AOD);
        machine.dispatch(PixelUdfpsStateMachine.Event.TOUCH_DOWN);

        PixelUdfpsStateMachine.Snapshot timeout = machine.dispatch(
                PixelUdfpsStateMachine.Event.NATIVE_TIMEOUT);
        assertTrue(timeout.nativeTimeoutHidden);
        assertFalse(timeout.pressActive);
        assertFalse(timeout.successActive);
        assertFalse(machine.dispatch(PixelUdfpsStateMachine.Event.SUCCESS).successActive);

        PixelUdfpsStateMachine.Snapshot restored = machine.dispatch(
                PixelUdfpsStateMachine.Event.SHOW_AOD);
        assertFalse(restored.nativeTimeoutHidden);
        assertTrue(machine.dispatch(PixelUdfpsStateMachine.Event.TOUCH_DOWN).pressActive);
    }

    @Test
    public void resetClearsAllVisualState() {
        PixelUdfpsStateMachine machine = new PixelUdfpsStateMachine();
        machine.dispatch(PixelUdfpsStateMachine.Event.SHOW_LOCKSCREEN);
        machine.dispatch(PixelUdfpsStateMachine.Event.TOUCH_DOWN);
        machine.dispatch(PixelUdfpsStateMachine.Event.SUCCESS);

        PixelUdfpsStateMachine.Snapshot reset = machine.dispatch(
                PixelUdfpsStateMachine.Event.RESET);
        assertEquals(PixelUdfpsStateMachine.Surface.HIDDEN, reset.surface);
        assertFalse(reset.pressActive);
        assertFalse(reset.successActive);
        assertFalse(reset.nativeTimeoutHidden);
    }

    @Test
    public void preservesReferenceAnimationTimingsAndExitClamp() {
        assertEquals(420L, PixelUdfpsStateMachine.stateTransitionDurationMillis());
        assertEquals(180L, PixelUdfpsStateMachine.pressExpandDurationMillis());
        assertEquals(160L, PixelUdfpsStateMachine.pressRetractDurationMillis());
        assertEquals(500L, PixelUdfpsStateMachine.successDurationMillis());
        assertEquals(100L, PixelUdfpsStateMachine.clampAodExitDurationMillis(1L));
        assertEquals(1_234L, PixelUdfpsStateMachine.clampAodExitDurationMillis(1_234L));
        assertEquals(2_000L, PixelUdfpsStateMachine.clampAodExitDurationMillis(9_999L));
    }

    @Test
    public void liveRefreshReconcilesAodAndTouchWithoutCachedEvents() {
        PixelUdfpsStateMachine machine = new PixelUdfpsStateMachine();

        PixelUdfpsStateMachine.Snapshot shown = machine.synchronizeLive(
                true, true, false);
        assertEquals(PixelUdfpsStateMachine.Surface.AOD, shown.surface);
        assertTrue(shown.pressActive);

        PixelUdfpsStateMachine.Snapshot released = machine.synchronizeLive(
                true, false, false);
        assertEquals(PixelUdfpsStateMachine.Surface.AOD, released.surface);
        assertFalse(released.pressActive);

        machine.dispatch(PixelUdfpsStateMachine.Event.HIDE);
        PixelUdfpsStateMachine.Snapshot hidden = machine.synchronizeLive(
                true, false, false);
        assertEquals(PixelUdfpsStateMachine.Surface.HIDDEN, hidden.surface);
    }

    @Test
    public void visibilityArgumentsSupportBooleanAndAndroidVisibilityIntegers() {
        assertEquals(Boolean.TRUE, PixelUdfpsStateMachine.visibilityArgument(
                new Object[] { true }));
        assertEquals(Boolean.FALSE, PixelUdfpsStateMachine.visibilityArgument(
                new Object[] { false }));
        assertEquals(Boolean.TRUE, PixelUdfpsStateMachine.visibilityArgument(
                new Object[] { 0 }));
        assertEquals(Boolean.FALSE, PixelUdfpsStateMachine.visibilityArgument(
                new Object[] { 8 }));
        assertEquals(null, PixelUdfpsStateMachine.visibilityArgument(
                new Object[] { "not-visibility" }));
    }

    @Test
    public void updateMonitorSuccessUsesItsOwningUiMech() {
        Object owningUiMech = new Object();
        Object staleFallback = new Object();
        String callbackClass =
                "com.oplus.systemui.biometrics.finger.udfps.OnScreenFingerprintUiMech$updateMonitorCallback$1";

        assertEquals(owningUiMech, PixelUdfpsStateMachine.resolveAuthenticationUiMech(
                callbackClass, owningUiMech, staleFallback));
        assertEquals(staleFallback, PixelUdfpsStateMachine.resolveAuthenticationUiMech(
                "com.oplus.systemui.statusbar.phone.OplusBiometricUnlockControllerExImpl",
                owningUiMech, staleFallback));
    }
}
