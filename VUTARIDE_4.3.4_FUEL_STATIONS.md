# VutaRide 4.3.4 – Fuel Station Discovery

## Based on
Directly based on VutaRide 4.3.3 Manual Fuel Management (versionCode 54). All existing app source files and features are retained; this release adds fuel-station discovery to the map/navigation screen.

## Changes
- Adds `FuelStationEngine` to query OpenStreetMap `amenity=fuel` objects through the public Overpass API.
- Searches a bounded corridor along the calculated route (sampled at approximately 4.5 km intervals, 1.8 km radius per sample), or a 6 km radius around the current GPS fix when no route is loaded.
- Parses node and way/relation center coordinates, station name/brand, opening-hours text, and explicit `fuel:diesel` / petrol octane tags when present.
- Offers All / Petrol / Diesel filters. Stations without explicit fuel tags remain marked as unknown; the app does not infer that every station sells both fuels.
- Ranks stations within 1.2 km of the route ahead of off-route results and shows approximate geometric route progress / straight-line distance.
- Provides an action to open each station location in Google Maps.
- Uses two public Overpass endpoints in sequence, bounded network timeouts, and no periodic polling. Lookup runs only after the user taps the search button.
- Version bumped to 4.3.4 / versionCode 55.

## Data and safety limitations
- OSM station coverage and fuel tags are community-maintained and can be incomplete, stale, or wrong. Empty results do not mean there is no station nearby.
- Route corridor coverage is an approximate search corridor, not a guarantee that every station on the road is found.
- Distances/progress are geometric estimates based on the route polyline and straight-line distance to nearby route vertices; they are not turn-by-turn road distances, detour calculations, or a guarantee that a station is accessible from the current carriageway.
- The app only labels petrol/diesel when explicit supported OSM tags are present. Unknown fuel type is shown as unknown. Opening-hours text is displayed as mapped and is not verified live.
- Public Overpass services can rate-limit or be unavailable. Search is on-demand; no background location polling or continuous network activity is added.

## Validation
- Source archive structure, Kotlin source text, version metadata, and ZIP integrity checked.
- Full Android Gradle build and physical-device tests are not run in this environment because Android SDK / Gradle build environment is unavailable.
