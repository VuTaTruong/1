# VutaRide 2.1.0 — Upgrade report

- Added Google Sign-In through Google Play services and Firebase Authentication.
- Added Firebase Cloud Firestore account-scoped synchronization for ride summaries and GPS track points. Sync pulls missing cloud rides before uploading local rides.
- Added Google Drive backup workflow through Android system document picker; user chooses Google Drive as destination/source.
- Expanded fitness analytics with activity categories, calories, average session duration and 30-day frequency.
- Preserved YouTube Mobile website inside WebView from 2.0.1 for search, video playback and browsing in-app.

## Owner setup required
1. Create Firebase project and register `com.vutaride.app`.
2. Add `app/google-services.json`.
3. Enable Google provider in Firebase Authentication and create Firestore database.
4. Configure OAuth Web client ID in `local.properties` as `GOOGLE_WEB_CLIENT_ID`; register signing SHA-1/SHA-256 fingerprints.
5. Apply Firestore rules restricting each user to `users/{uid}` where `request.auth.uid == uid`.

No credentials are embedded in this archive. Until configured, Google sign-in/cloud sync cannot operate. Drive backup uses the Android file picker and requires the Google Drive document provider to be available.

## Not yet included
- Scheduled/automatic Drive backup.
- Conflict resolution for editing/deleting the same activity on multiple devices; this version imports missing activities and uploads current local records.
- Longitudinal heart-rate/cadence recording or medical-grade health metrics.
- Guaranteed playback of every YouTube video; YouTube restrictions still apply.

## Validation
Source changes are packaged; no successful Gradle build, APK, Firebase deployment or physical-device test is claimed in this environment.
