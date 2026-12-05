# VutaRide 2.1.1 — Google Drive Daily Backup

## User-selected storage policy
- Storage destination: the user's Google Drive, in a visible folder named `VutaRide Backups`.
- Schedule: WorkManager periodic backup every 24 hours, subject to Android constraints (network connected and battery not low).
- First backup: one-time backup is queued immediately after Google sign-in; a manual “Sao lưu ngay” action is also available.
- Retention: keep the 30 newest backup archives in the VutaRide Backups folder.
- Archive content: SQLite ride database (including GPS track points) and the VutaRide profile SharedPreferences XML.
- Restore: download the newest archive from Drive, validate the SQLite database with `PRAGMA quick_check`, then replace the local database and profile. App restart is recommended after restore.
- Offline ZIP export/import remains available as a secondary manual recovery path.

## Implementation
- Added `DriveBackupManager.kt`: Google OAuth access token, Drive v3 REST API, folder creation, multipart ZIP upload, newest-backup download, retention cleanup, daily scheduling and restore.
- Added `DailyDriveBackupWorker` with connected-network and battery-not-low constraints.
- Google Sign-In requests the least-privilege `drive.file` scope. Files are stored in a normal visible Drive folder, not the hidden appDataFolder.
- Removed Firebase Auth/Firestore runtime dependencies and the previous Firestore sync manager because the selected design is Drive-only.
- No `google-services.json`, Firebase project or Web Client ID is required for Drive backup.

## Owner setup required
1. In Google Cloud Console, create/select a project and enable **Google Drive API**.
2. Configure the OAuth consent screen (app name/support email and test users if the app is still in testing).
3. Create an **Android OAuth client** for package `com.vutaride.app`, using the SHA-1 certificate fingerprint of the signing key used to build/install the app. Add SHA-256 if requested by the console.
4. Install the app, tap **Đăng nhập bằng Google**, and accept the Google Drive file access consent.
5. Confirm the `VutaRide Backups` folder appears in the signed-in Google Drive. Tap **Sao lưu ngay** once to verify upload; automatic backups then run daily when Android's WorkManager constraints are met.

## Operational notes
- WorkManager periodic work is inexact by Android design; “daily” means a 24-hour periodic interval, not an exact wall-clock alarm.
- Android may defer a backup while offline, in battery saver, or when the battery is low. The next eligible run will retry.
- The app keeps up to 30 archives. Old VutaRide backup files beyond that limit are deleted from the dedicated VutaRide Backups folder.
- Backup is blocked while a GPS activity is still recording to avoid copying a live SQLite database.
- GPX files exported separately outside the SQLite database are not included in the archive.
- Drive API/OAuth setup and a real-device upload/restore test are still required. This environment has no Android SDK/Gradle installation, so no successful APK build or live Drive test is claimed.
