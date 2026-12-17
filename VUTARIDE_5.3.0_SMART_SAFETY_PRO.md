# VutaRide 5.3.0 — Smart Safety Pro

## What changed
- Adds a conservative long-stop monitor to the Safety screen.
- A long stop is reported only after five continuous minutes of stationary speed samples (0–1.5 km/h) with usable GPS accuracy (0.1–35 m).
- Weak/missing GPS pauses accumulation so uncertain fixes do not create a false long-stop event.
- Movement at or above 3 km/h resets the event latch; stopping the ride resets the monitor.
- The latest event is stored locally in the existing `vutaride_safety` preferences.
- Monitoring runs while the Safety screen is open; it is not a background/always-on monitor. It pauses while the ride is paused/auto-paused.
- The monitor is advisory only: it does not send SMS, place calls, trigger SOS, or share location.

## Validation
- Added JVM unit tests for threshold, weak-GPS handling, movement reset, and ride-stop reset.
- Updated Android version to `versionCode 75`, `versionName 5.3.0`.
- Updated CI workflow display names.
- Android Gradle/Compose build and on-device validation must still be run in an Android SDK environment.
