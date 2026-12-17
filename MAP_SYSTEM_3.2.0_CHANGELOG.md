# VutaRide 3.2.0 – Map System Continuation

## Changes in this increment
- The Sport dashboard map now exposes the same five map layers as the dedicated navigation screen: OSM street, CyclOSM, OpenTopoMap terrain, Esri satellite, and OSM HOT.
- The selected map layer is persisted in `ride_map_settings` and shared with the navigation/history screens.
- Dashboard offline mode is persisted and shared with the navigation screen instead of resetting every time the dashboard is recomposed.
- Updated Android app version to 3.2.0 (versionCode 42).

## Existing map/navigation capabilities retained
- osmdroid map with live GPS overlay, recorded track polyline, planned route polyline, route bounds, and manual recenter controls.
- BRouter-based route calculation for the selected cycling profile, Nominatim place lookup, GPX import, Vietnamese TTS turn/deviation/speed prompts.
- MBTiles import validation and storage under the osmdroid base directory; offline mode disables network tile requests and relies on locally available archive/cache tiles.
- History route replay on the map.
- SOS location preview and coordinate link; SMS composer is user-confirmed and is not silently sent.

## Important limitations
- This increment does not add a bulk tile downloader. Downloading tiles from OSM/CyclOSM/OpenTopoMap servers is subject to each provider's usage policy; use an offline package from a source that explicitly permits offline use.
- MBTiles import is validated and stored for osmdroid archive discovery. Verify actual archive rendering with the specific MBTiles file on a physical device; provider-specific metadata/tiling schemes can differ.
- BRouter/Nominatim require network access; offline route calculation is not included.
- Live location sharing and SOS SMS delivery depend on user permissions, configured backend/contact details, and explicit user confirmation.
- No successful Gradle build or physical-device test is claimed in this environment.
