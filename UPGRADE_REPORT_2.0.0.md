# VutaRide 2.0.0 — Upgrade report

## Implemented
- Sport type selector in the GPS recording screen (cycling, walking, hiking, running, trail running, brisk walking, outdoor workout).
- Selected activity is passed through the foreground tracking service and stored in the existing ride name field. No destructive database migration is needed.
- Added a profile/account hub with local profile fields and an entry point to the existing application settings.
- Added ZIP backup/restore for the SQLite ride database and profile preferences, including a SQLite integrity check before restore and a guard against backup/restore while a session is still recording.
- Improved YouTube WebView configuration and embedded player loading; added visible load/HTTP errors, retry, and external YouTube fallback.
- Updated version metadata to 2.0.0 / versionCode 24 and refreshed the app header labels.
- Removed the original `local.properties` from the deliverable because it contained an API key. `local.properties.example` remains.

## Not implemented because project configuration is missing
- Production account registration/login, password reset, Google OAuth, multi-device sync, and cloud backup require an authentication/backend API and credentials. The app clearly labels profile storage as local rather than pretending cloud login is available.
- Fitness-specific calorie calibration and GPX export-file packaging are not included.

## Validation
- Reviewed changed Kotlin sources for balanced braces/parentheses and cross-file references.
- Could not run Gradle/Android compilation: the source archive has no Gradle wrapper and this environment has no installed Gradle/Android SDK.
- YouTube playback must still be tested on a real Android device. Some videos may disallow embedding under YouTube creator settings.
