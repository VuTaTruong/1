# VutaRide 4.6.4 – Logout, navigation order and Maps WebView fix

- App exit now explicitly stops the Media3 music playback foreground service and sends the ride tracking service its stop action before closing the activity task. Profile, ride history and Google Drive sign-in are retained.
- Bottom navigation has been regrouped into a consistent order: ride, bicycle, map, speed monitor, safety, music, YouTube, devices, analytics, history, fuel, dashboard, sync, account. All destination indices and persistent YouTube visibility were updated together.
- The embedded browser now removes Android WebView's `; wv` user-agent marker while retaining its Chromium version, enables browser media playback and zoom, and handles a renderer crash gracefully. This targets Google Maps compatibility while preserving the mini browser.

Build/runtime verification still needs to be performed in Android Studio on a device with Google Maps network access.
