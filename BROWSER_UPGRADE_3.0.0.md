# VutaRide 3.0.0 – Sport Professional Browser

## Browser additions
- Persistent per-tab WebView instances while switching tabs within the app.
- Address bar supports direct HTTP(S) URLs, domain shortcuts, and Google search.
- Back, forward, reload, home, stop, open-tab, close-tab controls.
- Local bookmarks and browsing history stored in app-private SharedPreferences.
- Clear browsing history and remove individual bookmarks.
- Basic downloads delegated to Android DownloadManager and public Downloads folder.
- Sport Professional charcoal/lime/orange visual direction retained.

## Important limitations
- This is a WebView-based browser, not Chromium/Chrome. Website compatibility, DRM, extensions, password sync, private browsing, full file-upload chooser, and cross-device sync are not implemented.
- Cookies are shared through Android WebView CookieManager; they are not exported or synced.
- Download behavior depends on the Android DownloadManager and website response headers.
- YouTube playback continuing when switching in-app tabs must be tested on target devices; background/lock-screen playback is not promised.
- Bookmarks/history are local to this app installation and are not included in Google Drive backup.
- No APK build or physical-device test is claimed.
