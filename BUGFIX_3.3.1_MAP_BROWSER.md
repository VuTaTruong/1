# VutaRide 3.3.1 – Map and Browser Stability Fix

## Changes
- Replaced the default osmdroid `MAPNIK` source with explicit HTTPS OpenStreetMap XYZ endpoints. The app blocks cleartext HTTP, so a legacy HTTP tile URL could leave only the dark map background visible.
- Kept the map north-up (`mapOrientation = 0`) so the map canvas does not rotate unexpectedly.
- Added a `GOOGLE MAPS` action in Ride Navigation. When a current GPS point is available it opens Google Maps at that coordinate; otherwise it opens Google Maps home.
- Centralized WebView tab disposal: stop loading, pause WebView/timers, detach it from its parent, navigate to `about:blank`, remove child views, then destroy it.
- On tab close, select the replacement tab before removing/destroying the active WebView; also clean up browser tabs when leaving the browser screen.

## Validation
- Source changes were reviewed for the reported map tile, tab-close and orientation symptoms.
- Android build was not run in this environment because the Gradle executable/wrapper is not present. Import the project in Android Studio and run `:app:assembleDebug` before installing on a device.

## Notes
- OpenStreetMap tiles require an internet connection unless the app has cached tiles or an imported MBTiles pack.
- The Google Maps action opens the Google Maps website/app externally; it is a fallback and does not replace the embedded map renderer.
