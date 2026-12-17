# VutaRide 4.5.1 – YouTube controls and map shortcut

- Added a native `Bản đồ` shortcut to the YouTube page; it switches the app's selected tab to the existing map screen without opening a second WebView.
- Added a native `Mở ứng dụng YouTube` action. It tries the official YouTube app with the current YouTube URL and falls back to the default browser when the app is unavailable.
- Corrected the known Kotlin source issues in the 4.5.0 tree: missing `horizontalScroll` import, `takeLast` called after converting the set to a list, and duplicate audio imports.
- Existing YouTube WebView, browser tabs, history, bookmarks, and map screen are retained.
