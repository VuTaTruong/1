# VutaRide 4.5.2 – Map page and multi-vehicle speed monitoring

- Added a dedicated Map page with Google Maps WebView search/view and a switch to the existing OSM-based VutaRide navigation screen.
- The Map page is a separate app destination; the existing YouTube screen and its source file are intentionally unchanged.
- Renamed the navigation item from “Xe máy” to “Giám sát tốc độ”.
- Clarified the speed-monitor page title and GPS description for bicycle, motorcycle, passenger car, and truck profiles.
- Starting GPS from the speed-monitor page now uses the selected vehicle profile (bike, motorcycle, car, or truck) instead of always starting a motorcycle activity.
- Existing OSM routing, offline map management, and navigation controls remain in the original RouteMapScreen.

Build/device validation must be performed in Android Studio on a machine with the required Android SDK and Gradle dependencies.
