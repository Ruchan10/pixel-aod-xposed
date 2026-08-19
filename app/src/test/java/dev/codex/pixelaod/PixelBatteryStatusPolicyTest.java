package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;

import android.os.BatteryManager;

import org.junit.Test;

public class PixelBatteryStatusPolicyTest {
    @Test
    public void connectedChargingShowsCharging() {
        assertEquals(PixelBatteryStatusPolicy.State.CHARGING,
                PixelBatteryStatusPolicy.resolve(48, BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_STATUS_CHARGING));
        assertEquals(" · Charging",
                PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.CHARGING));
    }

    @Test
    public void connectedFullShowsCharged() {
        assertEquals(PixelBatteryStatusPolicy.State.CHARGED,
                PixelBatteryStatusPolicy.resolve(100, BatteryManager.BATTERY_PLUGGED_AC,
                        BatteryManager.BATTERY_STATUS_FULL));
        assertEquals(" · Charged",
                PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.CHARGED));
    }

    @Test
    public void connectedHundredPercentNotChargingFallsBackToCharged() {
        assertEquals(PixelBatteryStatusPolicy.State.CHARGED,
                PixelBatteryStatusPolicy.resolve(100, BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_STATUS_NOT_CHARGING));
    }

    @Test
    public void unpluggedFullDoesNotClaimCharged() {
        assertEquals(PixelBatteryStatusPolicy.State.NONE,
                PixelBatteryStatusPolicy.resolve(100, 0, BatteryManager.BATTERY_STATUS_FULL));
    }

    @Test
    public void connectedUnknownOrDischargingHasNoSuffix() {
        assertEquals(PixelBatteryStatusPolicy.State.NONE,
                PixelBatteryStatusPolicy.resolve(80, BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_STATUS_UNKNOWN));
        assertEquals(PixelBatteryStatusPolicy.State.NONE,
                PixelBatteryStatusPolicy.resolve(80, BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_STATUS_DISCHARGING));
        assertEquals("", PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.NONE));
    }
}
