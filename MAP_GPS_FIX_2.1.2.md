# VutaRide 2.1.2 — Map tiles and current-location fix

## Changes
- Standard street map now uses osmdroid `TileSourceFactory.MAPNIK` instead of a manually assembled XY tile source.
- The osmdroid user-agent identifies the app and current version (`VutaRide/2.1.2`).
- Added a map reload control that recreates the MapView and retries tile requests.
- Location overlay now includes Android network location as well as GPS, and centers once when the first fix arrives.
- Route screen observes GPS/network location updates while visible and updates the current coordinate.
- The GPS action now obtains/awaits a current fix and sets the route origin to `Vị trí hiện tại`; route calculation uses that coordinate directly instead of sending it to geocoding.
- Permission state is passed into the map composable so the location overlay is created immediately after the user grants permission.

## User setup
1. Enable Location on Android.
2. Grant VutaRide precise location permission (approximate location can be less accurate).
3. Open Map & Directions and tap `LẤY VỊ TRÍ HIỆN TẠI`.
4. Wait for a GPS/network fix; tap `TẢI LẠI BẢN ĐỒ` if map tiles remain blank.
5. If using CyclOSM and its tiles are unavailable, switch back to standard OSM.

## Notes
- Online map tiles require internet access. OSM may throttle requests or be unavailable temporarily; use the standard OSM source and avoid bulk tile downloads.
- Current-location accuracy depends on device location settings, permissions, network and GPS reception.
- Source was updated and packaged; this environment has no Android SDK/Gradle installation or physical test device, so APK build and on-device verification are not claimed.
