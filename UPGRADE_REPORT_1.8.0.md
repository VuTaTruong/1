# VutaRide 1.8.0 — Change and readiness report

## Source reviewed
Supplied archive: `VutaRide_Android_1.7.0_Hybrid_Source.zip`.

## Changes
1. Added cursor-based `RideDatabase.forEachTrackPoint()` to stream GPS rows in timestamp order.
2. Added `getTrackPointCount()` and `getLastTrackPoint()` to avoid loading the full ride when checking GPX eligibility and restoring the last GPS anchor.
3. Removed the tracking service's duplicate in-memory list of all GPS locations. GPX export now reads directly from SQLite after queued writes are flushed.
4. Changed the eight-destination bottom navigation to a horizontally scrollable layout so labels are not squeezed on narrow screens.
5. Updated app metadata to 1.8.0 / versionCode 19.

## Existing foundations confirmed in 1.7.0
- SQLite WAL and foreign-key enforcement.
- Serialized background GPS persistence and a flush before finalization.
- Durable SQLite `sync_outbox` for ride create/update/delete events.
- Existing GPS foreground service, ride recovery, BLE CSC/HR parser, route/map, ride history, music, and bike screens.

## Not represented as completed
- Cloud authentication/API/sync/backup: no backend contract, host, credentials, or identity provider was supplied. The outbox is a local queue, not a live cloud sync service.
- BLE lifecycle: manager is still tied to the Bluetooth UI lifecycle; service-scoped ownership and reconnect policy require a larger change plus hardware tests.
- Sensor analytics: sensor history is not yet persisted as a time series.
- Production security/operations: encryption policy, privacy/retention rules, server-side admin/monitoring, release signing, and automated device tests remain open.

## Validation limitations
No Android SDK/Gradle build was run in this environment. Review was source-level only. Please run Gradle sync/build and the device acceptance checklist in README before release.
