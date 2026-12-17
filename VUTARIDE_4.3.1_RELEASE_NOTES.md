# VutaRide 4.3.1

Version 4.3.1 builds on the 4.3.0 Audio / YouTube / Map Foundation source.

### Included
- Dedicated selectable profiles: bicycle, motorcycle, passenger car, and large vehicle.
- Backward-compatible migration of the previous `Ô tô` preference to `Ô tô con`.
- Persistent large-vehicle height, width, and gross-weight inputs with range validation.
- Vehicle-specific route messages and transparent warnings about routing-data limitations.
- BRouter remains the bicycle route provider; OSRM public driving remains a shared fallback for motorized modes.

### Not yet enforced by the public fallback
- Motorcycle-only legal restrictions in Vietnam.
- Large-vehicle height, width, weight, road-class and conditional restrictions.

The public OSRM endpoint used in this build does not accept those vehicle-specific constraints per request. The app therefore warns users and does not label these fallback routes as legally/physically validated. A later engine integration with vehicle-specific OSM profiles is required to complete those capabilities.

### Validation status
- ZIP integrity and routing model compilation checked.
- Full Android Gradle build and device testing not run: no Gradle wrapper or Android SDK is available in this environment.
