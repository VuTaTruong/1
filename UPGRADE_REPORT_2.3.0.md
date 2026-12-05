# Upgrade report — VutaRide 2.3.0

VutaRide 2.3.0 advances the 2.2.0 Sport Professional build with user-imported MBTiles offline maps, persistent offline mode, Vietnamese spoken left/right route cues based on route geometry, configurable high-speed voice alerts, a poor-GPS-accuracy warning, and a seven-day training-distance chart.

All existing major modules are retained in source: GPS ride tracking, activities, route planning, GPX, ride history, Bluetooth sensors, local music, YouTube WebView, profile/account, and Google Drive backup.

## Important limitations
- Offline maps require a compatible `.mbtiles` file. The app does not download map regions itself.
- Map coverage and rendering depend on the imported archive's tile schema, zoom levels, and attribution/licence.
- Turn guidance is an approximation from route geometry, not full turn-by-turn navigation with street names or live traffic.
- Safety alerts are configurable prompts and not a substitute for road signs, judgement, or medical advice.
- Kotlin build/APK and real-device tests have not been run in this environment.
