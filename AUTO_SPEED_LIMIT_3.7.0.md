# VutaRide 3.7.0 – Automatic road speed-limit lookup

- Added an opt-in automatic speed-limit mode to the motorcycle speed monitor.
- During an active GPS ride, the foreground tracking service periodically queries nearby OpenStreetMap ways tagged with `maxspeed` through the Overpass API.
- The nearest mapped way with a parseable `maxspeed` value (within 40 m of a mapped geometry node) supplies the automatic threshold. `mph` values are converted to km/h.
- The existing overspeed alarm uses the automatic limit when a valid result is available. Otherwise it falls back to the rider's manual threshold.
- The UI displays the matched road name and lookup status.

## Important limitations

- This is a lookup of community-maintained OpenStreetMap `maxspeed` tags, not camera-based sign recognition and not an authoritative legal-speed database.
- Coverage and correctness vary by road and region; many Vietnamese roads may have no `maxspeed` tag. Conditional limits, vehicle-specific limits, direction-specific tags, temporary signs, and recent changes may not be represented.
- The lookup is approximate GPS-to-road matching; parallel roads or poor GPS accuracy can select the wrong road.
- If no usable data is returned, the app clearly falls back to the manually configured limit. Always follow posted signs and local regulations.
- Overpass requires internet access. Queries are throttled to reduce server load.
