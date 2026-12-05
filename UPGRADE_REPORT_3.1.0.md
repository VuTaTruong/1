# Upgrade report – VutaRide 3.1.0

Base: VutaRide 3.0.0 Sport Professional Browser.

### Implemented in source
- Normal-tab URL persistence and restore (up to 8 tabs); private tabs excluded.
- Private-mode session flag, no-cache WebViews, no history recording; documented cookie-isolation limitation.
- Android DownloadManager status/progress list and system download manager handoff.
- Heuristic reader view and status-bar fullscreen toggle.
- Per-origin geolocation allow-list; camera and microphone denied by default.
- Clear history, cookies, WebStorage and WebView cache.
- Optional manual two-way Google Drive bookmark merge; only bookmark metadata is synced.
- Version updated to 3.1.0 / versionCode 40.

### Validation performed
- Original 3.0.0 archive passed ZIP CRC validation before modification.
- Source archive assembled and will be CRC-checked after packaging.
- Kotlin source passed a parser-oriented check with no reported syntax/`expecting` errors. A standalone `kotlinc` run cannot resolve Android/Compose/Google dependencies and is not a project compilation.
- Android Gradle build and APK build were not run: this environment has no Gradle executable/wrapper and no configured Android SDK.
- No physical-device testing was performed.

### Known limitations
- WebView is not Chromium. Private mode does not have Chrome-grade cookie isolation.
- Download controls are delegated to Android's DownloadManager UI.
- Reader mode is heuristic text extraction.
- Location permission requires the app's Android location permission to have been granted. Camera/microphone are denied.
- Drive sync requires Google sign-in and the existing Drive OAuth scope to be configured in the Android project.
