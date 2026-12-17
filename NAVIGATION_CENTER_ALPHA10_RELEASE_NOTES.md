# VutaRide 5.6.0 Alpha 10 — Navigation Center

## Added
- Added a third section in the existing map page: Navigation Center.
- Added Waze and Google Maps launch actions using official universal deep-link/Maps URL patterns.
- Destination search text is passed to the selected navigation provider.
- Added vehicle selection (car, motorcycle, bicycle); Waze motorcycle mode is requested for motorcycles and Google Maps bicycling mode for bicycles.
- Persists last destination, selected provider and travel mode in app preferences.
- If the navigation app is not installed, universal HTTPS links may open the provider's web experience.

## Preserved
- Existing Web Browser map page and existing Journey Map / route-planning page remain available as separate sections.
- No GPS tracking, BLE, music/audio, YouTube, Smart Safety, emergency or backup source files were intentionally removed.
- Navigation launch hands off to Waze/Google Maps; VutaRide does not embed proprietary Waze traffic tiles or receive their live traffic data.

## Limitations / validation
- This is a source ZIP, not a compiled APK.
- No Gradle/Android SDK build or real-device validation was available in this environment.
- The external map provider calculates the route from the device's current location and its own location permission/settings.
- Motorcycle-specific routing support depends on the map provider and region.
