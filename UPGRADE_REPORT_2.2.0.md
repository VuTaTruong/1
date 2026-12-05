# VutaRide 2.2.0 — Sport Professional

## Preserved functionality
- GPS ride recording service with pause/resume, auto-pause, recovery after process/device restart, SQLite history and GPX export.
- Cycling, walking, brisk walking, hiking, running, trail running and outdoor workout activity labels.
- OSM street map, optional CyclOSM layer, route planning, GPX route import, off-route warning and voice prompt.
- Fitness summaries, bike garage, Bluetooth CSC/heart-rate sensor support, local music playback and YouTube mobile website in WebView.
- Google Sign-In authorization for Google Drive and daily Drive backup workflow from 2.1.1.

## Sport Professional UI
- Reworked the app header into a compact sport-performance identity with a live GPS/ready state and live distance while recording.
- Updated navigation selected/unselected colors and typography for better contrast.
- Brightened the lime sport accent, introduced an orange performance marker and added subtle outlines to metric cards.
- Updated map and analytics section headings to match the sport-oriented visual language.

## Map/GPS refinement
- The route map now receives the latest GPS/network location from the route screen.
- A fresh first location fix centers the map once; an explicit recenter request moves the camera to the current fix.
- Ongoing GPS updates do not continually recenter the camera, so users can pan and inspect the map.
- If the location button is pressed before a fix exists, the UI explains that it is waiting and the map centers when the listener receives the first fix.

## Version
- `applicationId`: `com.vutaride.app`
- `versionCode`: `30`
- `versionName`: `2.2.0`
- `compileSdk`: `35`; `minSdk`: `26`; Java/Kotlin target: `17`.

## Configuration
- YouTube Browser does not require `YOUTUBE_API_KEY`.
- Drive-only backup continues to require Google Cloud Drive API enablement and an Android OAuth client configured with the package name and signing certificate SHA-1.
- `local.properties` only needs the local Android SDK path (`sdk.dir`).

## Validation status
- Source modifications and archive packaging completed.
- No Gradle executable or Android SDK is installed in this environment; therefore Kotlin compilation and APK assembly were not run.
- Physical-device validation is still required for map tiles, GPS permission/provider behavior, background ride recording, Bluetooth sensors, YouTube playback, and Google Drive OAuth/upload/restore.
