# VutaRide 5.6.0 Alpha 03 – Emergency Center

## Delivered
- Added a dedicated bottom-navigation destination named **Khẩn cấp**.
- Added quick-dial cards for Vietnam emergency service numbers: 112 (rescue), 113 (police), 114 (fire), 115 (medical). They use `ACTION_DIAL`, never direct-call permission or silent calling.
- Added emergency contact name/phone editing and persistence using the existing `vutaride_safety` preferences shared with the Safety screen.
- Added a current-location request using `LocationManager.getCurrentLocation` on Android 11+ and `requestSingleUpdate` on Android 8–10. Displays coordinates, timestamp and accuracy when supplied by Android.
- Added an OSM map preview, Android share sheet, and prefilled SMS SOS composer. SMS opens the user's messaging app and requires the user to review and send. The composer is disabled until both a contact number and a fresh location are available.
- Added voice commands “mở khẩn cấp” and “SOS”; existing “mở an toàn” remains mapped to the Safety screen.
- Added a JVM unit test for the new voice commands.

## Safety and privacy behavior
- No `CALL_PHONE` or `SEND_SMS` permission is added.
- No automatic call or automatic SMS transmission occurs.
- Location permission is requested only when the user taps the location action.
- The emergency screen requests a new fix; it does not silently present an old cached fix as a fresh location.
- Emergency contact data remains local in the existing shared-preferences store.

## Version
- `applicationId`: `com.vutaride.app`
- `versionCode`: `81`
- `versionName`: `5.6.0-alpha03`

## Verification status
- `VoiceCommandRouter.kt` compiled successfully with Kotlin/JVM 1.9.0.
- AndroidManifest.xml parsed successfully as XML.
- ZIP integrity and required source-file presence checked.
- Full Android Gradle build, Android lint, full unit-test suite and real-device testing were **not run**: this environment has no Gradle executable or Gradle wrapper/Android SDK. Do not treat this Alpha build as field-verified emergency software.

## Real-device test checklist
1. Grant precise location and test GPS outdoors; verify timestamp and accuracy.
2. Deny location and verify the screen explains why it cannot create a location message.
3. Turn off Location Services and verify a clear error state.
4. Test all four dialer shortcuts and cancel without placing a call.
5. Save a contact and verify the existing Safety screen sees the same contact.
6. Compose an SOS SMS and verify the recipient/body; do not send during test.
7. Test share sheet and map preview.
8. Test on Android 8–10 and Android 11–16, including approximate-only permission.
