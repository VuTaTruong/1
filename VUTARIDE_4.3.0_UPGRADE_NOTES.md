# VutaRide 4.3.0 – Audio, YouTube layout and map foundation

## Changes in this source update

- Kept the 4.2.1 multi-vehicle structure and the separate Music and YouTube tabs.
- Added selectable audio signatures: Power Bass, Bass, Treble, Bass + Treble, Balanced, Vocal Clear and Hi-Fi Original.
- Added persistence of the selected preset EQ curve so a service restart does not silently restore a stale curve.
- Collapsed general browser controls while a YouTube URL is active, leaving the tab strip and WebView more vertical room for video viewing.
- Preserved the existing osmdroid in-app map, HTTPS tile sources, bounded tile cache, lifecycle hooks, GPS overlay and offline MBTiles support.
- Version bumped to 4.3.0 (versionCode 51).

## Google Maps integration status

The current app does **not** use the Google Maps Android SDK. The in-app navigation map is osmdroid/OpenStreetMap; the `GOOGLE MAPS` action in the current route screen launches the external Google Maps app/site. A true embedded Google Maps SDK implementation requires a Google Maps Platform API key enabled for Maps SDK for Android, with billing and Android app restrictions configured. No key was present in the supplied project, so this update does not insert a fake key or claim that Google Maps is integrated. The existing in-app OSM map remains the working fallback until a valid key is supplied or the user chooses to keep OSM.

## Verification

- Source-level checks and ZIP integrity can be performed on this package.
- A Gradle/Android build and device test have not been performed in this environment because the project archive does not include a Gradle wrapper and the environment does not provide the Android build toolchain.
