# VutaRide Android — Sport Professional

## Features carried forward
- GPS activities: cycling, walking, brisk walking, hiking, running, trail running and outdoor workout.
- Ride history and GPS track points in SQLite; profile details stored locally.
- In-app YouTube mobile website inside Android WebView, with navigation/search/playback staying within VutaRide.
- Existing maps, sensors, audio and fitness summaries remain in the project.

## Google Drive backup (selected configuration)
- Storage destination: the user's normal Google Drive, in a visible folder named **VutaRide Backups**.
- Login: Google Sign-In requests the `drive.file` OAuth scope. No Firebase project, `google-services.json` or Web Client ID is required for this Drive-only configuration.
- First backup: a one-time backup is queued after Google sign-in; the user can also tap **Sao lưu ngay lên Google Drive**.
- Automatic schedule: WorkManager schedules a periodic backup every 24 hours, when the device has a network connection and battery is not low. Android may defer the exact run time.
- Retention: keeps the 30 newest archives in the VutaRide Backups folder.
- Archive contents: `vutaride.db` (rides and GPS track points) and `vutaride_profile.xml` (personal profile).
- Restore: downloads the newest Drive archive, checks SQLite integrity, then replaces local database/profile. Restart VutaRide after restore.
- Manual ZIP export/import remains available for offline recovery.

### One-time Google Cloud setup
1. Open [Google Cloud Console](https://console.cloud.google.com/) and create/select a project.
2. Enable **Google Drive API** for that project.
3. Configure the OAuth consent screen. While the app is in testing, add the Google accounts that will test it.
4. Create an **Android OAuth client** with package name `com.vutaride.app` and the SHA-1 fingerprint of the certificate used to sign the APK. Add SHA-256 if requested.
5. Install VutaRide, open **Tài khoản**, tap **Đăng nhập bằng Google**, and accept the Drive permission.
6. Tap **Sao lưu ngay** once. Confirm that the **VutaRide Backups** folder and ZIP file appear in Google Drive.

### Backup behavior and limitations
- The 24-hour WorkManager interval is periodic, not an exact alarm at a fixed clock time. Android can defer it due to connectivity, battery saver, or system scheduling.
- Backups are blocked while a GPS activity is actively recording, to avoid taking an inconsistent SQLite copy.
- The archive includes SQLite history/track points and the profile. GPX files separately exported outside the database are not included.
- The app retains 30 most recent backup archives in its dedicated folder.
- Drive upload/restore requires the Google Drive API to be enabled and OAuth client configured. A real-device verification is required.

## Build
- JDK 17, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Android SDK 35.
- Open the project in Android Studio and run Gradle Sync, then build `app`.
- `applicationId=com.vutaride.app`, `versionCode=30`, `versionName=2.2.0`.
- `local.properties` only needs the local Android SDK path (`sdk.dir`). The YouTube module opens the official YouTube mobile website in WebView; no YouTube Data API key is required for normal browsing, search, and playback.

## YouTube browser
- Loads `https://m.youtube.com/` in Android WebView, so search, video selection and browsing stay inside VutaRide.
- YouTube controls availability, ads, age/region restrictions and playback policy. Google may restrict sign-in in embedded WebViews. No background audio extraction or video downloading is implemented.

## Validation status
Source changes are packaged. This environment does not have Gradle/Android SDK installed and no physical Android device is attached, so no successful APK build, OAuth consent, Drive upload/restore or device test is claimed.


## Map and GPS fix (2.1.2)
- Standard map tiles use osmdroid's MAPNIK tile source over HTTPS.
- Map screen includes a reload action for retrying tile downloads.
- Current location combines GPS and network location updates; the route origin can be set to `Vị trí hiện tại`.
- Grant Android location permission and enable Location services for current position.
- See `MAP_GPS_FIX_2.1.2.md` for details.


## VutaRide 2.1.3 — YouTube Browser First
- YouTube opens `https://m.youtube.com/` directly inside Android WebView.
- Search box accepts a YouTube search phrase or a URL.
- Back, forward, reload, home, stop-loading, cookies, DOM storage, and HTML5 media playback are enabled.
- `YOUTUBE_API_KEY` was removed from Gradle configuration; YouTube Data API is not needed for the browser experience.
- YouTube/Google may restrict sign-in or some playback scenarios inside embedded WebViews; public pages and videos may still be subject to region, age, embedding, and account restrictions.


## VutaRide 2.2.0 — Sport Professional
- Sport-focused visual system: graphite surfaces, high-contrast lime action color, orange performance accent, outlined metric cards and clearer active-recording state.
- Updated horizontal navigation selection colors and active destination typography.
- Map screen now receives the latest GPS/network location fix and can recenter on demand. The first fresh fix centers the map once; subsequent fixes do not continuously override manual map panning.
- Map recenter action reports when GPS is still acquiring a fix; the existing OSM street/cycling layers, GPX import, route planning, ride tracking, history, analytics, BLE, music, YouTube WebView and Google Drive backup are retained.

### 2.2.0 validation notes
- Source package only: Android Gradle/SDK toolchain is not installed in this environment, so Kotlin compilation and APK assembly have not been run.
- GPS centering, OSM tile delivery, YouTube WebView playback, Bluetooth sensors, and Drive OAuth/upload/restore still require a physical-device test.


## VutaRide 2.3.0 — Sport Pro Navigation

- Import licensed `.mbtiles` files for offline map use; offline mode disables network tile requests.
- Vietnamese voice prompts for approximate left/right turns while recording a loaded route.
- Configurable high-speed reminder and GPS accuracy warning.
- Seven-day distance-volume chart in analytics.
- See `README_2.3.0.md` and `SPORT_PRO_NAVIGATION_2.3.0.md` for setup, licensing, limitations, and test notes.


## VutaRide 2.4.0 — Sport Pro Safety
- Added an **An toàn** screen for an on-device emergency contact, latest-known location sharing, SMS-prepared SOS, and a dialer shortcut. The user explicitly sends the SMS or places the call; nothing is sent automatically.
- Location share is a one-time coordinate snapshot, not continuous live tracking. Emergency contact details are stored locally and are not included in Drive backups.
- The existing Open-Meteo weather card now shows heuristic thunderstorm/rain/wind reminders. These are not official weather alerts; network access and a ride GPS point are needed.
- See `UPGRADE_REPORT_2.4.0.md` for implementation details and limitations.

## VutaRide 2.5.0

- SOS an toàn có đếm ngược 10 giây và nút hủy; hết giờ chỉ mở trình soạn SMS, người dùng tự xác nhận gửi.
- Giữ thống kê, bản đồ offline qua MBTiles/cache, GPX, YouTube Browser và Google Drive backup từ 2.4.0.
- Chia sẻ vị trí hiện tại vẫn là tọa độ một lần, chưa có live tracking. Xem `UPGRADE_REPORT_2.5.0.md` để biết giới hạn và yêu cầu kiểm thử.


## VutaRide 2.6.0 – Live Tracking & Cloud Sync
- Added an opt-in HTTPS endpoint integration for foreground live ride sharing (15-second interval).
- Configure the endpoint in the Đồng bộ tab. The receiving backend is not bundled; deploy an authenticated, access-controlled endpoint before enabling sharing.
- This version does not guarantee background tracking after the app is closed.
See `UPGRADE_REPORT_2.6.0.md`.


## VutaRide 2.7.0 – Family Live Tracking
- Android có nút tạo liên kết theo dõi 12 giờ và chia sẻ qua hệ thống Android.
- Máy chủ tự triển khai nằm trong `server/`; xem `server/README.md` để cấu hình HTTPS, token và Docker.
- Chi tiết thay đổi: `UPGRADE_REPORT_2.7.0.md`.

## VutaRide 2.8.0 – Family Safety & Background Tracking
- GPS recording and opt-in live upload run from the location Foreground Service with an ongoing notification; GPS loss is surfaced after 20 seconds without an accepted fix.
- Bearer token is encrypted using Android Keystore. Live uploads are sent at up to 15-second intervals while the service receives location fixes.
- Family contacts, per-contact share links, link list/revocation, viewer-page access logs, and session-wide stop/revocation are included in the Android UI and self-hosted server.
- Server-side revocation is queued through WorkManager with network constraints and retry. A link may remain active until server confirmation or expiry; contact entries do not verify the identity of the person opening a bearer link.
- The self-hosted server is optional. Local recording and other non-cloud features work without it.
- See `UPGRADE_REPORT_2.8.0.md` and `server/README.md` for APIs, deployment requirements and limitations.

## Browser 3.1.0 – Sport Professional Upgrade

See `BROWSER_UPGRADE_3.1.0.md` for browser behavior and limitations. This release adds normal-tab restore, a limited WebView private mode, Android DownloadManager status, heuristic reader mode, status-bar fullscreen, per-site location allow-list, browser-data clearing, and optional two-way Google Drive bookmark sync. Private mode is not equivalent to Chrome Incognito because Android WebView cookies are shared within the app process.
\n\n## Map system 3.1.1\nSee `BIKETRACE_MAP_RECOVERY_REPORT.md` for recovered BikeTrace map assets, available OSM/CyclOSM/terrain/satellite/HOT layers, offline MBTiles workflow, SOS map preview, and outstanding validation.\n

## VutaRide 3.3.0 — Offline Map Pack Manager

- Added an offline MBTiles pack manager on the Navigation screen. It lists installed `.mbtiles` archives with metadata name, tile count, zoom range, file size and attribution when supplied by the archive.
- Import now validates SQLite integrity, the required MBTiles `tiles` columns and a non-empty tile table before installing the archive.
- Users can remove imported archives from the in-app list. Import/removal recreates the map view so osmdroid can discover the changed archive set.
- MBTiles archives are stored in osmdroid's configured base directory. osmdroid's archive provider discovers `.mbtiles` files in that directory; MBTiles metadata does not bind tiles to a named online tile source. See the osmdroid offline-map documentation and archive factory.
- Offline mode still blocks network tile requests. It does not download map regions; users must import a map package whose license permits offline use.
- Version: `versionCode=43`, `versionName=3.3.0`.

### 3.3.0 validation status
- Source and ZIP structure checks completed.
- Android Gradle compilation and APK assembly have not been run in this environment because Android SDK/Gradle are not installed. Test MBTiles rendering with representative archives on a physical device before release.
