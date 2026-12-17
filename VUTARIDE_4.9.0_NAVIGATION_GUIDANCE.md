# VutaRide 4.9.0 — Navigation Guidance

## Changes

- Added `NavigationGuidanceEngine` with three Vietnamese voice stages for an upcoming maneuver: approach (within 500 m), prepare (within 200 m), and turn now (within 60 m).
- Each stage is announced once per maneuver. A new maneuver or route reset starts a new sequence. If the first GPS fix is already close to a turn, the engine skips earlier stages rather than replaying them late.
- Extended geometric turn look-ahead to 600 m so the approach cue can be scheduled earlier.
- Added `RouteArrivalPolicy`: arrival requires three consecutive fixes within a radius of 30 m plus half the reported GPS accuracy, capped at 50 m. Invalid fixes reset the streak; a successful arrival is announced only once until reset.
- Integrated arrival detection with the active recorded ride and resolved destination. On arrival, the app asks the rider to stop safely; it does not automatically stop recording.
- Uses the existing Android TextToSpeech Vietnamese voice configuration; no new network speech service or dependency is introduced.

## Verification

- Unit tests cover stage ordering/deduplication, maneuver changes, reset, skipped stages, invalid measurements, GPS accuracy adjustment, consecutive arrival fixes, and one-shot arrival. All 8 guidance/arrival scenarios were compiled and executed in an isolated Kotlin harness.
- Android Gradle build and device-level GPS/TTS tests must still be run in Android Studio or CI. This source package was not represented as a verified APK.

## Safety note

Voice guidance is advisory and derived from route geometry. It does not include lane-level data or guarantee turn legality. Follow road signs, local restrictions, and actual road conditions.
