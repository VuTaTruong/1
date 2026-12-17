# VutaRide 4.3.2 – Traffic Alerts

## Based on
Directly based on `VutaRide_AndroidStudio_4.3.1_MultiVehicle_Routing`. Existing bicycle, motorcycle, passenger-car and large-vehicle route profiles are retained.

## Changes
- Added `TrafficAlertEngine` for parsing mapped OpenStreetMap speed-camera, enforcement, traffic-sign, hazard, railway-crossing, stop and crossing objects.
- Added proximity checks and conservative cooldown/deduplication to reduce repeated alerts.
- Added independent speed-alert settings storage for bicycle, motorcycle, passenger car and large vehicle profiles. Motorcycle settings remain backward compatible with the 4.3.1 `motor_speed_settings` preferences.
- Traffic object lookup is throttled by time and distance and only runs with an accurate GPS fix.
- Version bumped to 4.3.2 / versionCode 53.

## Important limitations
- OSM coverage is incomplete and community-maintained. No alert is proof that a camera/sign/hazard exists or that the road has no other restrictions.
- This version alerts only on objects explicitly mapped with supported OSM tags. It does not use device camera/computer vision to recognize roadside signs.
- Alerts are proximity-based, not lane/direction-aware; review the road and obey physical signs.
- Speed limit lookup still uses the existing maxspeed OSM flow and should be treated as advisory. A per-profile settings panel is included in the speed-monitor screen; selecting a profile also selects that active vehicle profile for speed-alert evaluation.

## Validation
- Source-level integration and ZIP integrity checked.
- Full Android Gradle build and physical-device GPS/network/audio tests not run in this environment (no Gradle wrapper/Android SDK available).
