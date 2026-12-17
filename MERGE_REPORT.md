# VutaRide 5.4.0 - Merge Report

## Base
- VutaRide_5.4.0_Background_Safety_Upgrade.zip

## Integrated from lint_fix6
- BLE scanner permission guards and SecurityException handling.
- Narrowed BLE scan cleanup exception handling in MainActivity.
- Android 13+ GATT descriptor write status uses BluetoothStatusCodes.SUCCESS.
- Corrected heading test expectation for -90 degrees (West).
- Added app/lint.xml for the Media3 UnstableApi lint opt-in configuration.
- Included LINT_FIX6_NOTES.md.

## Compatibility choice
MusicPlaybackService retains Kotlin's `@OptIn(UnstableApi::class)` annotation from the base archive. The module lint configuration is included separately; `@UnstableApi` is not substituted for Kotlin's opt-in annotation.

## Validation
- Source archives passed ZIP integrity checks.
- Merged source tree and XML configuration were checked for structural integrity.
- A Gradle/Android build was not run in this environment because the supplied project archive has no Gradle wrapper and no system Gradle executable is available. Please run Debug/Release builds in Android Studio before release.
