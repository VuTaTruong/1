# VutaRide 2.3.0 — Sport Pro Navigation

## Base and preserved features
- Based on the 2.2.0 Sport Professional project.
- Retains ride recording, pause/resume, auto-pause, recovery, SQLite ride history, GPX import/export, OSM/CyclOSM map layers, route planning, Bluetooth CSC/heart-rate sensors, local Hi-Fi playback, YouTube mobile WebView, user profile, and Google Drive daily backup workflow.
- Application ID remains `com.vutaride.app`.

## New in 2.3.0

### Offline map support
- Added Android document-picker import for user-provided `.mbtiles` archives.
- Validates that the imported SQLite archive contains the MBTiles `tiles` table before accepting it.
- Stores imported archives in osmdroid's configured base directory so osmdroid's archive provider can discover them when the map view is recreated.
- Added an offline toggle that disables network tile requests and persists the user's selection.
- Existing viewed-tile cache remains available.
- No bulk tile downloader is included. Users must obtain MBTiles from a provider/source whose licence permits offline use. Do not bulk-download tiles from the public OpenStreetMap standard tile server; respect each provider's terms and attribution requirements.

### Voice route guidance
- Added Vietnamese TextToSpeech locale and speech rate setup.
- When a ride is recording and a route is loaded, detects meaningful bearing changes in the route geometry and announces an approximate left/right turn with distance.
- Retains off-route voice alerts.
- Turn prompts are geometric estimates from route points, not a road-instruction feed: street names, lane guidance, traffic rules, and exact maneuver timing are not guaranteed.

### Safety prompts
- Added configurable voice warning when recorded speed exceeds a user-selected threshold (default 45 km/h, adjustable 10–100 km/h).
- Added visible warning when current GPS horizontal accuracy exceeds 50 m.
- The speed threshold is a personal alert setting, not a legal road speed limit or a medical safety guarantee.

### Performance analytics
- Added a seven-day distance-volume bar chart to the analytics screen.
- Existing weekly/monthly/yearly distance, elevation, activity breakdown, speed records, calories estimates, and personal records remain.
- Historical heart-rate zone analytics are not claimed: the current app only displays live BLE heart rate and does not persist a continuous HR series in ride history.

## Version and build configuration
- `versionCode`: 31
- `versionName`: `2.3.0`
- `compileSdk`: 35; `minSdk`: 26; Java/Kotlin target: 17.
- YouTube browser mode does not require a YouTube Data API key.
- Drive backup continues to use Google OAuth and Google Drive API configuration from the previous version.

## Validation status
- Source and project metadata updated; archive import validation and navigation logic reviewed statically.
- This environment does not provide Gradle/Android SDK, so Kotlin compilation, APK assembly, and device testing were not run.
- Required device tests: MBTiles compatibility and tile-source attribution, offline tile rendering, TTS Vietnamese voice availability, turn cue timing, speed/GPS warnings, background tracking, BLE sensors, YouTube WebView, and Google Drive backup/restore.
