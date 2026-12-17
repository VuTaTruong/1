# VutaRide 4.3.5 – History, Auto Pause & Low Fuel Alerts

## Base
- Built directly on the VutaRide 4.3.4 Fuel Stations source archive.
- Android versionCode: 56
- Android versionName: 4.3.5
- No database schema migration required; existing ride and GPS history is retained.

## Changes
- Analytics is now restricted to cycling sessions. Walking, running and other activities are not included in bicycle training statistics.
- Added a cycling-session RESET action. The current session is finalized into history, then a new GPS session starts from zero; existing history is not erased.
- History now has tabs: Tổng hợp, Xe đạp, Xe máy, Ô tô, Xe tải.
- History RESET LỌC returns to the combined view. Delete-current-tab and delete-all actions require explicit confirmation and remove corresponding GPS points through the existing database delete path.
- Added Xe tải to the activity selector.
- Existing Auto Pause/Resume GPS logic applies to bicycle, motorcycle, passenger-car and truck sessions. It pauses elapsed/moving time while stopped and resumes after consecutive moving GPS samples. The existing configurable stop threshold and delay remain in Ride Settings.
- Added estimated low-fuel alert at <= 5 km for motorcycle, passenger car and truck. It uses the manually entered tank capacity, full-tank records, odometer and calculated L/100 km consumption. It sounds once per active trip and keeps the warning in the foreground notification.
- If there is insufficient fuel history, invalid odometer data, or a fill-up is entered during the active trip (where the trip offset cannot be trusted), the automatic range alert is suppressed rather than guessing.
- Fuel screen also displays a low-range warning when its calculated range is <= 5 km.

## Data and safety notes
- All fuel remaining/range values are estimates, not sensor measurements.
- Auto Pause is based on GPS speed and a configurable dwell period; it cannot identify a red light specifically. It treats sustained low speed/standing still as a pause, and resumes after consecutive moving fixes.
- History is categorized from the saved activity name; old/default names are retained and unknown non-bike activities appear only in Tổng hợp.
- No existing rides or track points are migrated or discarded by this release.

## Validation
- ZIP archive integrity and extraction checked.
- Source comparison against 4.3.4: existing files retained; edited MainActivity, RideTrackingService, FuelManagementScreen and app version metadata; added this changelog.
- Kotlin parser pass: no syntax/"expecting" diagnostics in edited Kotlin sources when parsed with kotlinc. Full semantic compilation is not possible in this environment because Android/Compose dependencies and Gradle are unavailable.
- No Gradle build, emulator test or physical Android device test has been run.
