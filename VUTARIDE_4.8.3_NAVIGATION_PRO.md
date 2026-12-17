# VutaRide 4.8.3 — Navigation Pro Geometry

## Changes

- Added `RouteSnap` and `nearestRouteSnap` to project a GPS fix onto route segments rather than comparing only against sampled route vertices.
- The snap result includes segment index, interpolation fraction, snapped coordinate, perpendicular distance and cumulative distance along the route.
- Longitude wrapping handles routes that cross the antimeridian. Invalid coordinates and degenerate segments are skipped safely.
- Turn look-ahead now starts from the nearest route segment, reducing errors when route points are sparsely sampled.
- Off-route alerts and automatic rerouting now account for reported GPS accuracy, capped at an additional 50 m of tolerance, to reduce false alerts from noisy fixes.
- Added JVM tests for segment projection, sparse routes, antimeridian crossing and invalid segments.

## Compatibility

- `applicationId`: `com.vutaride.app` (unchanged)
- `versionCode`: 68
- `versionName`: 4.8.3
- SQLite schema, GPX representation, MBTiles packs, route provider APIs and TTS interface are unchanged.

## Verification

- Pure geometry logic is compiled and exercised with a lightweight GeoPoint-compatible test stub in this environment.
- Static source/configuration checks and ZIP integrity checks are performed.
- Android Gradle build, Android lint, APK assembly and physical-device GPS validation require Android SDK/Gradle and must still be run in Android Studio or CI.
