# VutaRide 3.1.0 – Sport Professional Browser Upgrade

Built on the 3.0.0 source tree. The sports, GPS, mapping, safety, audio and server modules are retained unchanged.

## Browser changes
- Normal tabs are saved locally and up to eight HTTP(S) tabs are restored at next launch. Private tabs are excluded from tab persistence.
- Private-mode tabs do not add entries to browser history and use WebView's no-cache mode. **Android WebView shares its cookie store across WebViews in one app process; this implementation is not cookie-isolated like Chrome Incognito.** Turning private mode off clears WebView cookies and website storage, which may sign the user out of regular sites.
- Download manager view queries Android DownloadManager for title, state and progress. Android's system Downloads UI remains the place for detailed pause/resume/open operations; those controls vary by Android version and download source.
- Reader view extracts article/main/body text into a simplified readable page. It is heuristic and may not work on every site; reload restores the original page.
- Full-screen control hides the Android status bar while browser screen is active.
- Per-origin location permission allow-list is stored locally. Camera and microphone WebView permission requests are denied by default; no app runtime-permission grant flow is implemented for them.
- Clear browsing data removes local history, WebView cookies, website storage and WebView cache. Cookie deletion can sign the user out of websites.
- Optional Google Drive bookmark sync merges bookmark entries by URL and newest timestamp. Only bookmark title, URL and timestamp are uploaded; browsing history, cookies and passwords are not uploaded. User must already be signed into Google with Drive scope granted. Sync is manual from the Bookmarks dialog after enabling Drive in the browser toolbar.

## Important limitations / verification
- This remains an Android WebView browser, not Chromium/Chrome. Extensions, password sync, full browser engine compatibility and Chrome-grade private-profile isolation are not provided.
- DownloadManager behavior depends on Android and server response headers.
- Reader mode is best-effort text extraction, not a full readability engine.
- Location permission relies on the app's Android location permission already being granted. Camera/microphone are denied.
- Google Drive bookmark sync requires the existing Google sign-in configuration and OAuth Drive scope to be correctly configured in the user's Android build.
- No Gradle build, APK build or physical-device test is claimed for this source package.
