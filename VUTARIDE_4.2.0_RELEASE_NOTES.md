# VutaRide 4.2.0 – Multi-vehicle routing refinement

## Kept intact
- Bicycle mode and its BRouter profiles (Trekking, MTB, E-bike).
- Motorcycle and car mode selectors.
- Existing map, GPS tracking, GPX, offline map, safety, audio and YouTube modules.

## Changes
- Persist the selected vehicle mode in SharedPreferences so the last selected mode is restored after app restart.
- Add a small vehicle-routing model (`RideVehicle`) to centralize vehicle labels and fallback ETA assumptions.
- For OSRM motor-vehicle routes, use the provider's returned route duration instead of calculating ETA only from a fixed average speed.
- Keep a clearly labeled fallback ETA for bicycle routes or responses without a provider duration.
- Clear the previous route and provider ETA when switching vehicle modes to prevent displaying stale route data.
- Bump Android version to 4.2.0 / versionCode 49.

## Routing limitations (important)
- Bicycle routing continues to use BRouter profiles.
- Motorcycle and car routing currently use the public OSRM `driving` graph. It is a general motor-vehicle baseline, not a dedicated motorcycle/car restriction engine.
- Do not assume that the motorcycle route avoids every motorcycle prohibition, or that the car route accounts for height, weight, axle load, toll class, restricted zones or vehicle dimensions.
- Always obey posted signs and local rules. The app must not present map routing as legal clearance.
- The public geocoding/routing endpoints have availability and rate limits; production use should move behind a managed provider or self-hosted routing service with caching and attribution controls.

## Build verification
The source archive was structurally checked. A Gradle/Android SDK build was not run in this environment; compile and device testing remain required.
