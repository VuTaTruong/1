# VutaRide 2.4.0 — Sport Pro Safety

## Preserved from 2.3.0
- Multi-activity GPS recording, ride recovery, pause/resume and SQLite ride history/track points.
- OSM/CyclOSM maps, route planning, licensed MBTiles import and offline tile mode.
- Vietnamese approximate turn prompts, off-route and GPS accuracy prompts.
- Bluetooth heart-rate/cadence sensors, analytics, local Hi-Fi player and YouTube Mobile WebView.
- Google Drive backup workflow and profile management.

## New in 2.4.0

### Safety center and SOS
- Added a dedicated **An toàn** destination in the bottom navigation.
- User can save an emergency contact name and phone number locally on the device.
- User can request Android location permission, read the most recent known GPS/network location, and share a Google Maps coordinate link through Android's share sheet.
- SOS opens the SMS application with a prefilled emergency message and location link; the user must review and press Send. The app does not silently send SMS or place calls.
- A separate call action opens the system dialer for the saved contact. It does not place a call automatically.
- Location sharing is a one-time coordinate snapshot, not continuous live tracking. Emergency contact preferences are local app preferences and are not included in the current Drive archive.

### Weather ride safety prompts
- Expanded the existing Open-Meteo current weather card with advisory prompts for thunderstorm weather codes, elevated precipitation probability/current rainfall, and strong wind.
- These are app-side heuristic reminders, not official weather warnings or a guarantee of safe conditions. Weather requires network access and a recent ride GPS point.

## Version
- `applicationId`: `com.vutaride.app`
- `versionCode`: 32
- `versionName`: `2.4.0`
- No new third-party dependencies or API keys were added.

## Validation and limitations
- ZIP integrity, manifest XML parsing, and Kotlin parser-level syntax scan were checked.
- Full Android compilation, APK assembly, runtime permission flow, SMS-app compatibility, GPS accuracy, weather API behavior, and physical-device testing were not performed because Gradle/Android SDK and a test device are unavailable in this environment.
- SOS is user-confirmed only. It is not a replacement for local emergency services.
