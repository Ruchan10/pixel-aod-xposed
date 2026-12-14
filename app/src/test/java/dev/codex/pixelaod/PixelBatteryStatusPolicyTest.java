package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;

import android.os.BatteryManager;

import org.junit.Test;

import java.util.Locale;

public class PixelBatteryStatusPolicyTest {
    @Test
    public void connectedChargingWithoutWattageShowsRegularChargingWithBullet() {
        assertEquals(PixelBatteryStatusPolicy.State.CHARGING,
                PixelBatteryStatusPolicy.resolve(48, BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_STATUS_CHARGING));
        assertEquals(" \u2022 Charging",
                PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.CHARGING));
    }

    @Test
    public void connectedChargingSpeedTiersMatchAndroid17WattageThresholds() {
        assertEquals(PixelBatteryStatusPolicy.State.CHARGING_SLOWLY,
                PixelBatteryStatusPolicy.resolve(89, BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_STATUS_CHARGING, 500_000, 5_000_000, false));
        assertEquals(" \u2022 Charging slowly",
                PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.CHARGING_SLOWLY));

        assertEquals(PixelBatteryStatusPolicy.State.CHARGING,
                PixelBatteryStatusPolicy.resolve(65, BatteryManager.BATTERY_PLUGGED_AC,
                        BatteryManager.BATTERY_STATUS_CHARGING, 2_000_000, 5_000_000, false));

        assertEquals(PixelBatteryStatusPolicy.State.CHARGING_RAPIDLY,
                PixelBatteryStatusPolicy.resolve(40, BatteryManager.BATTERY_PLUGGED_AC,
                        BatteryManager.BATTERY_STATUS_CHARGING, 3_000_000, 9_000_000, false));
        assertEquals(PixelBatteryStatusPolicy.State.CHARGING_RAPIDLY,
                PixelBatteryStatusPolicy.resolve(40, BatteryManager.BATTERY_PLUGGED_AC,
                        BatteryManager.BATTERY_STATUS_CHARGING, -1, -1, true));
        assertEquals(" \u2022 Charging rapidly",
                PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.CHARGING_RAPIDLY));

        assertEquals(PixelBatteryStatusPolicy.State.CHARGING_WIRELESSLY,
                PixelBatteryStatusPolicy.resolve(55, BatteryManager.BATTERY_PLUGGED_WIRELESS,
                        BatteryManager.BATTERY_STATUS_CHARGING, 1_500_000, 5_000_000, false));
        assertEquals(" \u2022 Charging wirelessly",
                PixelBatteryStatusPolicy.suffix(PixelBatteryStatusPolicy.State.CHARGING_WIRELESSLY));
    }

    @Test
    public void connectedFullShowsCharged() {
        assertEquals(PixelBatteryStatusPolicy.State.CHARGED,
                PixelBatteryStatusPolicy.resolve(100, BatteryManager.BATTERY_PLUGGED_AC,
                        BatteryManager.BATTERY_STATUS_FULL));
        assertEquals(" \u2022 Charged",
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

    @Test
    public void suffixLocalizesAllChargingTiersForSimplifiedAndTraditionalChinese() {
        assertEquals(" \u2022 \u6b63\u5728\u6162\u901f\u5145\u7535",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING_SLOWLY, Locale.SIMPLIFIED_CHINESE));
        assertEquals(" \u2022 \u6b63\u5728\u5145\u7535",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING, Locale.SIMPLIFIED_CHINESE));
        assertEquals(" \u2022 \u6b63\u5728\u5feb\u901f\u5145\u7535",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING_RAPIDLY, Locale.SIMPLIFIED_CHINESE));
        assertEquals(" \u2022 \u6b63\u5728\u65e0\u7ebf\u5145\u7535",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING_WIRELESSLY, Locale.SIMPLIFIED_CHINESE));
        assertEquals(" \u2022 \u5df2\u5145\u6ee1",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGED, Locale.SIMPLIFIED_CHINESE));

        assertEquals(" \u2022 \u6162\u901f\u5145\u96fb\u4e2d",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING_SLOWLY, Locale.TRADITIONAL_CHINESE));
        assertEquals(" \u2022 \u5145\u96fb\u4e2d",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING, Locale.TRADITIONAL_CHINESE));
        assertEquals(" \u2022 \u5feb\u901f\u5145\u96fb\u4e2d",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING_RAPIDLY, Locale.TRADITIONAL_CHINESE));
        assertEquals(" \u2022 \u7121\u7dda\u5145\u96fb\u4e2d",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGING_WIRELESSLY, Locale.TRADITIONAL_CHINESE));
        assertEquals(" \u2022 \u5df2\u5145\u98fd",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.CHARGED, Locale.TRADITIONAL_CHINESE));
        assertEquals("",
                PixelBatteryStatusPolicy.suffix(
                        PixelBatteryStatusPolicy.State.NONE, Locale.SIMPLIFIED_CHINESE));
    }
}
