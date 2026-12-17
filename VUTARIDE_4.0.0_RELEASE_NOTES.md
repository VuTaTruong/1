# VutaRide 4.0.0 – Stability, battery and ride safety

## Based on the supplied 3.7.0 Android Studio project

This release consolidates and hardens existing project capabilities rather than claiming that every planned feature is newly implemented.

### Included in the project
- Embedded OpenStreetMap/osmdroid map with street, cycling, terrain, satellite and HOT layers.
- MBTiles import and local tile cache for offline map use. Offline coverage exists only for tiles/MBTiles already present on the device; there is no automatic region downloader in this build.
- GPS ride recording in a location foreground service, pause/resume, auto-pause, recovery after process interruption, GPX export and local ride history.
- Motorcycle speed monitor with manual threshold, optional OpenStreetMap `maxspeed` lookup and user-selected alert audio.
- Route search through Nominatim + BRouter and GPX import, plus spoken turn cues for an available route.
- Safety screen with emergency contact, location sharing and a cancellable countdown that opens the SMS composer; it does not silently send SMS or automatically call emergency services.
- Existing music playback service and existing Drive backup/sync components.

### 4.0 stability and battery changes
- Avoid duplicate map-screen location subscriptions while the foreground ride recorder is already providing live GPS points.
- When not recording, the route screen uses slower location update intervals and larger distance filters (network: 10 s / 15 m; GPS: 5 s / 10 m).
- The embedded map's own location overlay is disabled while recording, preventing a second osmdroid GPS provider from competing with the foreground tracking service.
- OpenStreetMap speed-limit lookups are throttled more conservatively: require GPS accuracy of 30 m or better, wait at least 90 seconds between queries, and generally require 150 m of movement before another lookup (up to 240 seconds while near the same place).
- Reduce Overpass query radius and network timeouts to limit unnecessary data use and long waits.
- App version updated to 4.0.0 (versionCode 47).

### Important limitations / not claimed as complete
- Route calculation currently uses BRouter cycling profiles; it is not yet a validated motorcycle-specific routing engine. Do not rely on it for motorcycle restrictions, tolls, highway access, or legal routing.
- Automatic speed limits are community OpenStreetMap `maxspeed` tags, not camera-based sign recognition or an authoritative legal database. Missing/ambiguous data falls back to the rider's manual setting.
- SOS requires the user to review and press Send in Android's SMS app; no silent dispatch is implemented.
- Crash detection is not implemented as a reliable emergency detector in this release.
- Offline map support uses imported MBTiles and cached tiles; it does not guarantee that an entire city or route is available offline.
- No cloud account, API key, backend endpoint or third-party service has been provisioned by this packaging step.

### Build verification
The source archive was checked and the changed Kotlin/Gradle files were inspected. This environment does not contain a Gradle wrapper or installed Gradle/Android SDK, so an Android build and device test could not be run here. Run `./gradlew assembleDebug` (or Android Studio > Build APK) in an Android SDK-equipped environment before installing on a phone.
