# VutaRide Android — Sport Professional

## Current source baseline — VutaRide 5.6.0 Alpha 10 Fix 7

- Android package: `com.vutaride.app` (kept stable for in-place upgrades).
- `versionCode=92`, `versionName=5.6.0-alpha10-fix7` (see `app/build.gradle.kts`).
- Toolchain: Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Java 17, compile/target SDK 35, min SDK 26.
- This source ZIP is an **Alpha / pre-release baseline**, not a verified production release. It does not include `gradlew` or the Gradle wrapper JAR; open it in Android Studio or use the CI workflow to build it.

### Features present in this source tree

- GPS activity recording, pause/resume, ride history, track storage, GPX import/export and sport statistics.
- OSM-based map/navigation foundation, route calculation, reroute policy, traffic/fuel lookup and offline map-pack management.
- Web map/browser and YouTube screens, audio playback/DSP, Bluetooth sensor integration and cloud live-location sharing.
- Emergency center, SOS/location sharing, call screening and the Smart Safety / SMS protection foundation.
- Google Drive backup/restore and local ZIP backup/restore.

### Smart Safety / SMS implementation boundary

- Call screening and SMS role flows are present, with local rules, allow/block lists, risk scoring and a local filtered-message store.
- SMS protection requires the user to explicitly assign VutaRide as the default SMS app and grant the relevant Android permissions/role. Android/Google Play distribution policies may restrict SMS and call-log permissions.
- MMS handling currently records receipt events only; MMS PDU decoding, media storage and full MMS conversations are **not implemented**.
- A complete SMS conversation inbox, migration of existing SMS history, dual-SIM/RCS handling and comprehensive delivery-state handling are not claimed as complete.
- Scam detection is heuristic and offline. It can produce false positives or miss scams; it is not sender authentication or a guarantee of protection.

### Backup behavior

- Google Drive backup uses the user's Google account and the `drive.file` scope. The Drive API and a matching Android OAuth client must be configured in Google Cloud before real-device testing.
- Periodic backup uses WorkManager and may be deferred by Android. Backups are blocked during active GPS recording to avoid copying an inconsistent database.
- The archive includes the ride database and profile; separately exported GPX files and every app preference are not necessarily included.
- Restore replaces local database/profile data; restart the app after restore. Keep an independent copy before testing restore.

### Build and verification

1. Open the project root in Android Studio with JDK 17 and Android SDK Platform 35 installed.
2. Sync Gradle, then run `:app:testDebugUnitTest`, `:app:lintDebug` and `:app:assembleDebug`.
3. Run device tests for GPS/background recording, navigation/WebView, audio/Bluetooth, emergency flows, SMS default-role behavior, Drive backup/restore and Android 8–15 compatibility.

The repository CI workflow performs Kotlin compilation, unit tests, Android Lint and a debug APK build. A source review or successful ZIP check is not a substitute for a successful CI build and real-device validation. See `REVIEW_AND_HARDENING_REPORT_5.6.0.md` for the current review findings and remaining release gates.

## Current release – VutaRide 4.3.4
- Based on VutaRide 4.3.3 Manual Fuel Management; adds on-demand nearby / on-route fuel-station discovery using OpenStreetMap Overpass data.
- Existing bicycle, motorcycle, passenger-car, large-vehicle, fuel log, map, audio, YouTube, safety and cloud features are carried forward.
- `applicationId=com.vutaride.app`, `versionCode=55`, `versionName=4.3.4`.

## Current release – VutaRide 4.5.2
- Added a dedicated Map page with Google Maps WebView search/view, external map-app opening, and a switch to the existing OSM VutaRide navigation screen.
- Renamed the main “Xe máy” destination to “Giám sát tốc độ”; speed profiles are bicycle, motorcycle, passenger car and truck.
- GPS start from the speed-monitor page now follows the selected vehicle profile.
- The YouTube screen source and behavior are intentionally unchanged in this release.
- `applicationId=com.vutaride.app`, `versionCode=59`, `versionName=4.5.2`.


## Current release – VutaRide 4.8.2

- `applicationId=com.vutaride.app`, `versionCode=67`, `versionName=4.8.2`.
- Extracts automatic reroute policy into `NavigationEngine.kt`; Compose UI now delegates consecutive off-route sample tracking and the 45-second reroute cooldown to this small stateful component.
- Requires three consecutive off-route samples before requesting a reroute, resets the sample counter when the device returns within the configured threshold, and prevents duplicate reroute requests while a reroute is already active.
- Resets navigation progress when a GPX route or newly calculated route replaces the active route. A failed attempt retains the cooldown to avoid rapid repeated network requests.
- Adds JVM tests for consecutive samples, on-route reset, active reroute suppression, cooldown, invalid measurements and explicit reset.
- Preserves route providers, navigation voice prompts, application ID, SQLite schema, existing route formats and MBTiles data.

## Previous release – VutaRide 4.8.1

- `applicationId=com.vutaride.app`, `versionCode=66`, `versionName=4.8.1`.
- Extracts route geometry and turn-detection calculations from the large activity source into `RouteNavigationMath.kt`, a focused, Android-framework-independent navigation utility.
- Replaces Android `Location` object allocation in route geometry calculations with tested great-circle distance and bearing calculations; handles invalid coordinates, compass normalization, and antimeridian crossing.
- Adds JVM tests for cardinal headings, compass labels, distance calculations, left-turn detection, straight routes, short routes and invalid coordinates.
- Keeps the existing route providers, navigation UI, application ID, database schema, and user data unchanged.
- Retains the 4.8.0 staged MBTiles replacement/rollback safety and its tests.
- CI checks Kotlin unit tests and Android lint before assembling the debug APK.

## Previous release – VutaRide 4.8.0

- `applicationId=com.vutaride.app`, `versionCode=65`, `versionName=4.8.0`.
- Offline MBTiles replacement is staged and validated before the previous map archive is retired. If validation or installation fails, VutaRide attempts to restore the previous working archive.
- Added JVM unit tests for successful replacement, validation rollback, and rejection of staged files outside the destination directory.
- Preserves the existing app identity, ride database schema, and user data.

## Previous release – VutaRide 4.7.1
- Restricts WebView geolocation permission to HTTPS origins on `google.com` and its subdomains; arbitrary pages cannot inherit the app's location permission.
- Blocks insecure HTTP subresources inside HTTPS pages using `MIXED_CONTENT_NEVER_ALLOW`.
- Adds JVM unit tests for trusted-origin checks and adds Android lint to the CI build.
- Keeps `applicationId=com.vutaride.app`, local SQLite schema, GPS services, music playback, DSP, Bluetooth and backup formats unchanged.
- `versionCode=64`, `versionName=4.7.1`.

## Build
- JDK 17, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Android SDK 35.
- Open the project in Android Studio and run Gradle Sync, then build `app`.
- `local.properties` only needs the local Android SDK path (`sdk.dir`). The YouTube module opens the official YouTube mobile website in WebView; no YouTube Data API key is required for normal browsing, search, and playback.

## YouTube browser
- Loads `https://m.youtube.com/` in Android WebView, so search, video selection and browsing stay inside VutaRide.
- YouTube controls availability, ads, age/region restrictions and playback policy. Google may restrict sign-in in embedded WebViews. No background audio extraction or video downloading is implemented.

## Validation status
Source changes are packaged and ZIP integrity is checked. This environment has no Gradle installation, Gradle wrapper or Android SDK, so no successful APK build or device test is claimed.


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


## VutaRide 4.8.3 — Navigation Pro

Route deviation is now measured against route segments instead of sampled vertices. GPS accuracy is included in the off-route tolerance (capped at 50 m), and turn look-ahead begins from the nearest route segment. See `VUTARIDE_4.8.3_NAVIGATION_PRO.md` for details and verification limits.


## VutaRide 4.9.0 — Navigation Guidance

Turn guidance now has three deduplicated voice stages (approach, prepare, and turn now). Destination arrival requires three consecutive GPS fixes within an accuracy-adjusted radius and is announced once per destination. Turn look-ahead extends to 600 m. This remains advisory guidance: always follow road signs and conditions. See `VUTARIDE_4.9.0_NAVIGATION_GUIDANCE.md` for details and verification limits.


## VutaRide 4.9.1 — Navigation Dashboard

Adds a live navigation dashboard with a prominent next-turn arrow, turn distance, remaining route distance measured along the route geometry, trip state, destination-arrival state, and reported GPS accuracy. The dashboard is advisory and does not replace road signs or verified lane-level navigation. See `VUTARIDE_4.9.1_NAVIGATION_DASHBOARD.md` for implementation notes and verification limits.


## VutaRide 4.9.2 – GPS Resilience

- Dashboard hiển thị trạng thái tín hiệu GPS: ổn định, yếu, chưa có fix hoặc mất cập nhật.
- Đánh giá độ mới của fix bằng `SystemClock.elapsedRealtime()` để tránh sai lệch khi đồng hồ hệ thống thay đổi.
- Cảnh báo GPS cũ sau 25 giây; phân loại độ chính xác yếu khi sai số lớn hơn 35 m.
- Bổ sung unit tests cho các ngưỡng, dữ liệu thiếu và thời điểm không hợp lệ.
\n\n## VutaRide 5.0.0 – Smart Cockpit\n\n- Bổ sung cụm đồng hồ tốc độ dạng vòng cung trong Vehicle Dashboard.\n- Hiển thị hướng di chuyển, sai số GPS, độ cao tăng và thời gian chuyến đi.\n- Thang hiển thị tốc độ thích ứng theo nhóm phương tiện; đây không phải giới hạn tốc độ pháp lý.\n

## VutaRide 5.1.0 – Connected Cockpit

- Chế độ Cockpit tập trung, ẩn thanh điều hướng để ưu tiên thông tin chuyến đi.
- Tốc độ lớn, GPS, quãng đường, thời gian, tốc độ trung bình/tối đa và độ cao.
- Lối tắt chuyển nhanh sang Bản đồ và Nhạc; thoát bằng nút Back hoặc nút trên giao diện.
- VersionCode 73 / VersionName 5.1.0.
- Chưa xác nhận Android build trên môi trường này; xem `VUTARIDE_5.1.0_CONNECTED_COCKPIT.md`.


## VutaRide 5.2.0 – Voice & Safety
- Vietnamese voice commands for safe tab navigation and ride-status readout.
- Microphone permission is requested only on explicit user action; no background listening.


## VutaRide 5.3.0 — Smart Safety Pro
- Added foreground Safety-screen long-stop monitoring, with weak-GPS filtering and a local event record.
- Safety monitor is advisory only and never triggers SOS or sends messages automatically.


## VutaRide 5.4.0 – Background Safety
- Giám sát dừng lâu ngay trong dịch vụ GPS foreground, hoạt động khi chuyển tab.
- Cảnh báo riêng khi GPS mất tín hiệu/tắt GPS và khi dừng liên tục ít nhất 5 phút.
- Có công tắc bật/tắt giám sát nền trong Trung tâm An toàn.
