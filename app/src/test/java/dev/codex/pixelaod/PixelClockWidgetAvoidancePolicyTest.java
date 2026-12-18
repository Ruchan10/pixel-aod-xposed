package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PixelClockWidgetAvoidancePolicyTest {

    @Test
    public void matchesColorOsLockscreenWidgetsAndExcludesSecurityViews() {
        assertTrue(PixelClockWidgetAvoidancePolicy.isLockscreenWidgetCandidate(
                "com.oplus.keyguard.plugin.WidgetPlugin", ""));
        assertTrue(PixelClockWidgetAvoidancePolicy.isLockscreenWidgetCandidate(
                "android.widget.FrameLayout", "oplus_keyguard_widget_container"));
        assertTrue(PixelClockWidgetAvoidancePolicy.isLockscreenWidgetCandidate(
                "com.oplus.systemui.keyguard.clockstyle.KeyguardStyleWidgetView", ""));
        assertFalse(PixelClockWidgetAvoidancePolicy.isLockscreenWidgetCandidate(
                "com.oplus.keyguard.security.widget.PinSimpleLockInputWidget", ""));
        assertFalse(PixelClockWidgetAvoidancePolicy.isLockscreenWidgetCandidate(
                "com.oplus.systemui.keyguard.clock.big.widget.MyCustomizedFrameLayout", ""));
        assertFalse(PixelClockWidgetAvoidancePolicy.isLockscreenWidgetCandidate(
                "dev.codex.pixelaod.PixelClockHostView", "keyguard_widget"));
    }

    @Test
    public void shiftsClockAndDateUpOnlyWhenDateCollidesWithLockscreenWidget() {
        assertEquals(0f, PixelClockWidgetAvoidancePolicy.resolveVerticalShiftUpPx(
                2400f, 500f, 1400f, 1600f, 180f, 40f), 0.01f);
        assertEquals(160f, PixelClockWidgetAvoidancePolicy.resolveVerticalShiftUpPx(
                2400f, 500f, 1480f, 1360f, 180f, 40f), 0.01f);
        assertEquals(320f, PixelClockWidgetAvoidancePolicy.resolveVerticalShiftUpPx(
                2400f, 500f, 1700f, 1100f, 180f, 40f), 0.01f);
    }

    @Test
    public void shiftsLargeClockAndTwoLineForecastAboveUdfpsSensor() {
        // OnePlus 12 portrait geometry: 3168px tall, UDFPS top ~2193px, 2-line forecast bottom ~2436px.
        float shift = PixelClockWidgetAvoidancePolicy.resolveBottomClearanceShiftUpPx(
                3168f, 808f, 2436f, 2193f,
                PixelClockWidgetAvoidancePolicy.UDFPS_MIN_TOP_RATIO,
                PixelClockWidgetAvoidancePolicy.UDFPS_MAX_TOP_RATIO,
                384f, 72f);
        assertEquals(315f, shift, 0.01f);
        // When stack bottom already clears UDFPS + padding, no shift is applied.
        assertEquals(0f, PixelClockWidgetAvoidancePolicy.resolveBottomClearanceShiftUpPx(
                3168f, 808f, 2100f, 2193f,
                PixelClockWidgetAvoidancePolicy.UDFPS_MIN_TOP_RATIO,
                PixelClockWidgetAvoidancePolicy.UDFPS_MAX_TOP_RATIO,
                384f, 72f), 0.01f);
    }
}
