# Pixel AOD for OPlus

[简体中文](README.zh-CN.md) | English

An Xposed module that brings a Google Pixel–style Always-On Display (AOD) and lockscreen clock to ColorOS / OxygenOS devices.

## Features

- **Pixel Clock & Typography**: Google Sans Flex variable clock with smooth lockscreen-to-AOD transitions, customizable weight, width, roundness, and dynamic Monet or pure white clock colors.
- **At a Glance & Weather**: Supports both System Weather (CN ColorOS & Global OxygenOS) and Breezy Weather (enable **Data sharing** in Breezy Weather → **Settings** → **External modules**), with a built-in Google Weather icon pack, tomorrow's forecast, weather alerts, and upcoming calendar events.
- **AOD Notifications & Media**: Monochrome AOD notification icons, media playback info, OPlus Fluid Cloud / system status icon adaptation (including ColorOS 17 flashlight), and compatibility with `com.fankes.coloros.notify`.
- **Pixel Notification Peek**: Optional Pixel-style incoming notification display on AOD.
- **Fingerprint & AOD Behavior**: Optional Pixel fingerprint icon, HDR press glow, Monet unlock ripple, pocket mode, and Power Saving AOD enhancements (wake on notification / keep on while charging).
- **Material 3 Expressive UI**: Clean settings app with Dynamic Color, Chinese/English support, and one-tap SystemUI restart.

## Requirements

- ColorOS / OxygenOS device (tested on ColorOS 16 / 17, Android 16 / 17)
- LSPosed or Vector (libxposed API 101)

## Installation

1. Download the latest APK from [Releases](https://github.com/nonlog/pixel-aod-xposed/releases) and install it.
2. Enable the module in LSPosed / Vector (scope `com.android.systemui` is declared automatically).
3. Restart SystemUI or reboot your device.

## Build

```bash
./gradlew :app:assembleDebug
```

## Roadmap / TODO

### P1 — Core Android 17 Parity
- [x] **Charging clock breathing animation**: Play the native 400ms variable-weight morph animation (`wght ±200`) on the clock when plugging in a charger.
- [x] **Seamless 2-line forecast size transition**: Clone and animate `contextualTitleView` inside `PixelClockSizeTransitionLayer` during `LARGE ↔ SMALL` clock transitions.
- [x] **Inline Next Alarm in Smartspace**: Display the upcoming alarm icon and time inline in the Smartspace date/weather row.
- [x] **Estimated charging time remaining**: Show remaining time until full (and charging limit state) in the bottom battery indication.

### P2 — Polish & Extended Features
- [ ] **Lockscreen Smartspace tap actions**: Open Calendar / Weather when tapping the date, weather, or forecast card on the lockscreen.
- [ ] **Per-digit minute transition animation**: Smooth horizontal digit translation when clock digit widths change.
- [ ] **Flashlight Smartspace reminder & Lockscreen Owner Info**: Surface active flashlight reminder in Smartspace and optional system lockscreen owner text.
- [ ] **AOD Promoted Notifications (Live Updates)**: Support Android 16/17 promoted live-update capsules between the clock and AOD notification icon row.

## Credits

- **COUI Expressive (COE)** by [1-dot](https://github.com/1-dot) ([Telegram Group](https://t.me/couiexpressive)) — this project draws inspiration from COUI Expressive for its Pixel clock and in-display fingerprint (UDFPS) integration; special thanks to [1-dot](https://github.com/1-dot) for the original work.

## License

All Rights Reserved. This repository is provided for personal learning and non-commercial exchange only; no open-source license is granted.
