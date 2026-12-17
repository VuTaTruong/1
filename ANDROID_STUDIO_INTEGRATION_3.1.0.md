# VutaRide Android Studio – Full Integration Package

## Source of truth
This Android Studio project is based on `VutaRide_Android_3.1.0_Sport_Professional_Browser_Upgrade`.
The integrated 3.1.0 Android application source, resources, Gradle configuration, and optional
self-hosted family live-sharing server are retained. The smaller Android Studio upgrade's
standalone helper modules (`GpxCodec`, `RideStats`, `RideMap`, `BleSensorScanner`) are also
preserved as supplementary source files; the 3.1.0 `MainActivity` remains the application entry
point because it already contains the broader Sport Professional feature set.

## Important carried-over features
- Vietnamese text-to-speech navigation prompts, route-deviation warning, and high-speed safety reminder.
- SOS safety screen with saved emergency contact, latest-known GPS location, a cancellable 10-second
  countdown, and an SMS composer handoff. The user must review and press Send; the app does not
  silently send emergency SMS.
- Location Foreground Service for GPS recording and opt-in live ride sharing with persistent
  notification; GPS-loss status is surfaced after a timeout.
- Family live tracking, share-link creation/revocation workflow, and optional self-hosted server.
- Music playback service and DSP audio processing modules.
- BLE GATT sensor manager, ride database/history, maps, GPX and analytics features already in 3.1.0.
- Sport Professional UI and the browser features documented in `BROWSER_UPGRADE_3.1.0.md`.

## Build and verification
- Project configuration: Android Gradle Plugin 8.7.3, Kotlin 2.0.21, JDK 17, compile/target SDK 35.
- Open this folder in Android Studio, allow Gradle Sync, then build the `app` module.
- This packaging step does not establish that an APK builds or that device features work. No Android
  SDK/physical-device test is claimed here. Test GPS, notification permission, TTS language availability,
  Bluetooth permissions, SOS SMS handoff, media playback, OAuth/Drive, and the optional server on a
  real device before release.

## Safety and privacy notes
- Grant location and notification permissions when Android requests them.
- SOS is not an automatic emergency dispatch service. It opens the SMS composer after the countdown.
- Live sharing is opt-in and requires the configured HTTPS backend. Do not publish bearer links publicly.
- Android WebView private mode has the cookie-isolation limitation documented in `BROWSER_UPGRADE_3.1.0.md`.
