# VutaRide 4.9.2 – GPS Resilience

## Changes
- Added `GpsSignalPolicy` to classify the latest location fix as good, weak, or stale/no-fix.
- Dashboard now shows GPS quality and freshness separately from the numeric accuracy estimate.
- Fix age uses monotonic elapsed realtime, not wall-clock time.
- A fix older than 25 seconds is stale; reported accuracy above 35 m is weak.
- Added unit tests for fresh, weak, stale, missing, and invalid measurements.

## Validation
- Pure Kotlin policy checks are run independently with `kotlinc` in the available build environment.
- Android Gradle build/device GPS validation still requires Android SDK, Gradle and a physical test device.

## Safety
GPS quality labels are informational. They do not replace visual checks, road signs, or safe driving judgment.
