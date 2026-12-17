# VutaRide 4.9.1 — Navigation Dashboard

## Scope

- Adds a high-contrast live guidance panel to the route screen.
- Shows a large left/right/forward symbol, next-turn direction and distance when a turn is available.
- Shows remaining route distance calculated from the GPS point projected onto route segments, not straight-line distance to the destination.
- Shows trip state (preview, recording, rerouting, arrived) and reported GPS accuracy.
- Keeps destination arrival and turn announcements in the existing 4.9.0 guidance engine.

## Safety and limitations

- Turn direction is inferred from route geometry; this is not lane-level guidance and does not provide verified lane assignments.
- “Continue along route” means no meaningful bend was found in the current look-ahead, not that the road is guaranteed straight.
- Route geometry and ETA depend on the selected routing provider and may be incomplete or unsuitable for vehicle restrictions. Always follow posted signs and actual road conditions.
- GPS accuracy is displayed as reported by Android and may be stale or unavailable.

## Verification

- Added a pure geometry unit test for remaining distance along a projected route position, including an invalid-route case.
- Static project/version/workflow and XML checks are run for this source package.
- A full Android Gradle build, APK installation, and on-road GPS/TTS validation require Android SDK/Gradle and a physical device; they are not claimed by this source-only delivery.
