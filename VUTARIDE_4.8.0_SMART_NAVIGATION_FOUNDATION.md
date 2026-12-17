# VutaRide 4.8.0 – Smart Navigation Foundation

## Scope of this upgrade

This release hardens offline map-pack replacement. Earlier code deleted an existing MBTiles archive before renaming the newly imported archive into place. A rename failure at that point could leave the user without the previous working map.

## Changes

- Added `AtomicFileInstaller`, which stages a new file in the destination directory, preserves the old file under a temporary backup name, installs the staged file, and validates the installed result before deleting the backup.
- If installation or validation fails, the installer removes the failed replacement and attempts to restore the previous archive.
- Updated `OfflineMapPackManager.import` to use the installer after MBTiles structural/integrity inspection.
- Added JVM tests covering successful replacement, rollback after failed validation, and rejection of staged files outside the destination directory.
- Bumped Android version to `4.8.0` / versionCode `65` and updated CI artifact labels.

## Compatibility and data safety

- `applicationId` remains `com.vutaride.app`.
- `minSdk`, `targetSdk`, and compile SDK are unchanged.
- Ride database schema remains version 3; no database migration is introduced.
- Existing ride history, preferences, and installed MBTiles archives are not intentionally modified by the upgrade. An archive is replaced only when a newly imported archive passes validation.

## Verification

The file replacement helper is platform-independent Kotlin/JVM and can be compiled/tested separately. The repository CI workflow runs `testDebugUnitTest`, `lintDebug`, and `assembleDebug`.

A full Android Gradle build and device-level MBTiles import test have not been run in this environment because the Android SDK/Gradle build toolchain is unavailable here. Treat the source as prepared for Android Studio/CI verification, not as a verified APK release.
