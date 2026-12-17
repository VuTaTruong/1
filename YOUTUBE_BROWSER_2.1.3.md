# VutaRide 2.1.3 — YouTube Browser First

## User experience
The YouTube section now opens the actual YouTube mobile website (`https://m.youtube.com/`) inside the app's Android WebView. Users can search from the address field, open URLs, browse recommendations and playlists, play videos on YouTube pages, and navigate with back/forward/reload/home controls without intentionally launching the external YouTube app.

## Configuration
- No `YOUTUBE_API_KEY` is needed for the browser experience.
- `local.properties` is only for machine-local Android SDK configuration (normally managed by Android Studio).
- The existing app ID remains `com.vutaride.app`; version is `2.1.3` / versionCode `29`.

## WebView behavior
- JavaScript and DOM storage enabled for the modern mobile site.
- Cookies and third-party cookies enabled for site behavior.
- HTML5 media playback enabled; playback still requires a user gesture.
- HTTPS-only mixed-content policy and Safe Browsing enabled.
- Navigation remains in the WebView.

## Known limitations
YouTube and Google may block or limit sign-in in embedded WebViews. Some videos may be unavailable due to regional, age, account, copyright, or embedding restrictions. Background playback and bypassing YouTube Premium restrictions are not implemented. A live device test is required to validate playback on the target Android/WebView version.
