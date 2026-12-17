# VutaRide 1.6.0 — Static audit and change report

## Scope
Reviewed the supplied 1.5.0 Android source archive: Gradle configuration, Android manifest, README, and the Kotlin application/service/database files. The 1.6.0 changes intentionally preserve the existing app structure, navigation, visual styling, and feature set.

## Changes made

1. **Ride database migration**
   - Bumped the SQLite schema from version 1 to version 2.
   - Added a non-destructive v1-to-v2 migration and an index for ride-history ordering.
   - Enabled SQLite foreign-key enforcement and write-ahead logging.
   - Existing ride and track-point rows are retained during migration.

2. **Ride rename**
   - Connected the existing History screen rename action to `RideDatabase.renameRide()`.
   - Added a small Material 3 rename dialog using the existing app styling.
   - Trims names, rejects empty names, and limits names to 80 characters.

3. **Ride deletion cleanup**
   - Deletes track points and the ride row in a database transaction.
   - Attempts to remove the associated GPX export after the database transaction succeeds.

4. **Ride recovery after reboot**
   - Persists the accumulated active elapsed duration and Android boot count.
   - Detects a reboot using boot-count change, with elapsed-realtime rollback as a fallback.
   - Re-anchors the elapsed clock after reboot without counting device downtime as riding time.
   - Preserves the existing pause/auto-pause state and previously accumulated ride time.

5. **Release metadata**
   - Updated version name to `1.6.0` and version code to `17`.
   - Updated README with the changes and validation limitations.

## Findings not changed in this pass

- **BLE lifecycle:** the current GATT manager is owned by the Bluetooth screen and is closed when that screen leaves composition. Moving it to a process/service-scoped owner is a larger lifecycle change and needs real sensor testing; it was not changed in this conservative audit pass.
- **GPS database writes:** each accepted location is inserted synchronously from the location callback. WAL improves database concurrency but does not move writes off the callback thread. A serialized background writer should be implemented with ordering and shutdown guarantees in a separate tested change.
- **Long-ride memory:** the tracking service retains all ride points in memory for GPX generation and recovery. Large rides can increase memory use. Streaming GPX export from the database is recommended.
- **Navigation:** off-route detection is point-based rather than nearest-segment-based; turn-by-turn instructions and automatic rerouting are not implemented in this source.
- **Analytics:** calories remain zero and sensor time-series are not persisted to ride history.
- **Privacy:** ride coordinates and GPX are not encrypted by the current implementation; backup policy and a privacy policy need a product decision.

## Validation

- Source archive integrity checked before extraction.
- Reviewed changed Kotlin sections and Gradle metadata.
- Kotlin compiler syntax scan did not report parser errors in the changed Kotlin files; Android symbols cannot be resolved without the Android SDK/dependency classpath.
- **Android Gradle build not run:** this environment has no Gradle executable/wrapper and no Android SDK installation. Therefore no APK build success is claimed.
- Physical-device validation is still required for GPS foreground-service behavior, BLE sensors, reboot recovery, music playback, and Android 13–15 permission behavior.

## Suggested device test checklist

1. Upgrade an existing 1.5.0 installation and confirm ride history remains intact.
2. Start, pause, resume, and stop a ride; verify distance and elapsed time.
3. Reboot during an unfinished ride and verify elapsed time is retained while downtime is excluded.
4. Rename a ride, leave History, return, and verify the new name persists.
5. Delete a ride and confirm its track points and GPX export are removed.
6. Record a ride while switching between app screens; verify the foreground GPS notification remains active.
7. Pair CSC and heart-rate sensors and verify data reception on supported hardware.
