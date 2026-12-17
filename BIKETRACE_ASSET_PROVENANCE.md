# BikeTrace APK map assets – provenance

These files were extracted from the user-provided `com.slydroid.biketrace.apk` for this VutaRide integration:
- GPS status PNGs (green/yellow/red/off) and GPS-start image.
- `map_in_retro.json` map-style JSON.

The APK also contains compiled Android drawable resources for map style icons (default, OSM1/OSM2, satellite, terrain, custom1/custom2) and a history-map layout. Compiled binary XML resources were inspected but not copied as source XML because they are not directly valid Android source resources. The app's Kotlin map implementation is VutaRide's own osmdroid integration; no claim is made that BikeTrace's proprietary source code was recovered.
