# VutaRide 4.8.2 — Navigation Engine Extraction

## Scope

This release extracts the automatic reroute decision policy from the Compose route screen without changing route-provider APIs or stored route formats.

## Changes

- Added `NavigationEngine`, a small stateful component responsible for counting consecutive off-route samples and applying a reroute cooldown.
- Automatic rerouting requires three consecutive samples beyond the user-configured deviation threshold. A sample back within the threshold resets the consecutive counter.
- Suppresses reroute requests while a reroute is already in progress and enforces a 45-second cooldown between attempts. The cooldown is retained after a failed attempt to avoid rapid repeated network requests.
- Resets progress when a GPX or newly calculated route replaces the active route.
- Added JVM tests covering sample thresholds, recovery to the route, active reroute suppression, cooldown, invalid measurements and explicit reset.

## Compatibility

- `applicationId`: `com.vutaride.app` (unchanged)
- `versionCode`: 67
- `versionName`: 4.8.2
- Route provider selection, TTS prompts, SQLite schema, GPX format and MBTiles pack format are unchanged.

## Verification

- Pure Kotlin navigation policy checks are run independently in this environment.
- Source checks confirm the previous Compose-owned sample counter and timestamp are removed and reroute decisions are delegated to `NavigationEngine`.
- Android Gradle compilation, JUnit execution, lint, APK assembly and on-device GPS/network testing still require Android SDK/Gradle and must be run in Android Studio or CI. No APK build success is claimed here.
