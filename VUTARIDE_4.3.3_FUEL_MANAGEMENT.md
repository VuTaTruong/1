# VutaRide 4.3.3 – Manual Fuel Management

## Scope
- Adds a dedicated **Nhiên liệu** tab without removing the existing bicycle, motorcycle, car, truck, map, audio, YouTube, safety, or cloud features.
- Keeps a separate local fuel profile for motorcycle, passenger car, truck, and bicycle.
- Supports manual fuel type and tank-capacity configuration.
- Records odometer reading, liters added, unit price, calculated total cost, full-tank status, timestamp, and optional note.
- Persists fuel records locally with SharedPreferences JSON; no network access, account, OBD adapter, or background polling is required.

## Calculations
- Fuel consumption is calculated only between two consecutive full-tank records: liters added after the previous full fill through the current full fill divided by odometer distance, multiplied by 100.
- Estimated remaining fuel uses tank capacity, partial top-ups after the latest full fill, odometer distance since that fill, and the latest calculated consumption.
- Estimated range = estimated remaining liters / L per 100 km × 100.
- Until two full-tank records with valid increasing odometer readings exist, consumption, remaining fuel, and range remain unavailable rather than fabricated.
- All remaining-fuel and range values are estimates, not readings from the vehicle.

## Notes and limitations
- Fuel history is currently stored locally on this Android installation and separately by vehicle type. Cloud synchronization/export is not added in this release.
- The bicycle profile is retained but fuel metrics are not shown for it. Electric vehicles can be selected as a fuel type, but battery state-of-charge/range is not inferred.
- Nearby fuel-station discovery and on-route fuel-station alerts are not included in this release; they require a separate map/POI data integration and freshness/coverage checks.
- This source archive has not been Gradle-built or device-tested in this environment because no Gradle wrapper or installed Gradle/Android SDK is present.
