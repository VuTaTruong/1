# VutaRide 4.3.1 — Multi-Vehicle Routing Foundation

## Base
Built on `VutaRide_AndroidStudio_4.3.0_Audio_YouTube_MapFoundation.zip`.

## Changes
- Split route choices into Bicycle, Motorcycle, Passenger Car, and Large Vehicle.
- Preserved legacy `"Ô tô"` preference by migrating it to `"Ô tô con"` in the UI.
- Added persistent large-vehicle dimensions (height, width, gross weight) with input-range validation.
- Added vehicle-specific route status messages and explicit limitations.
- Kept BRouter for bicycle routes and OSRM public driving as a clearly-labelled shared fallback for motorized modes.
- Added version 4.3.1 / versionCode 52.

## Important routing limitations
The public OSRM endpoint used by this project exposes a generic driving profile. Its public route API does not accept motorcycle legality rules or per-request truck height/width/weight constraints. Therefore this release does **not** claim that motorcycle routes are legally validated for Vietnam or that large-vehicle routes avoid all restricted roads. Large-vehicle dimensions are saved for the next routing-engine integration but are not yet enforced by the current public OSRM fallback.

A production-grade motorcycle / heavy-vehicle router requires a routing backend configured with suitable OSM access tags and vehicle-specific profiles (including `motorcycle`, `motorcar`, `hgv`, `maxheight`, `maxwidth`, `maxweight`, and conditional restrictions), plus regional data quality checks for Vietnam.

## Validation
Static source inspection only. Gradle build and on-device route tests were not run in this environment.
