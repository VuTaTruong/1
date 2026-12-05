# VutaRide 2.1.3 — Browser-first YouTube update

## Included
- Replaced the YouTube Data API-powered discovery/player UI with the real YouTube mobile site at `https://m.youtube.com/` embedded in Android WebView.
- Added an address/search field plus back, forward, reload, home and stop controls. Search phrases are sent to YouTube's mobile search page.
- Enabled JavaScript, DOM storage, cookies, third-party cookies and HTML5 media playback in WebView; kept HTTPS mixed-content blocking and Safe Browsing.
- Removed the `YOUTUBE_API_KEY` Gradle property and BuildConfig field. Normal YouTube browsing/search/playback no longer needs a YouTube Data API key.
- Bumped app version to 2.1.3 (versionCode 29).
- Preserved the 2.1.2 OSM map and GPS changes in this source package.

## Configuration
- Android Studio may create `local.properties` automatically. It contains the machine-specific `sdk.dir`; it is not a YouTube credential file.
- No Firebase or YouTube Data API key is required for this browser feature. Existing Google Drive backup OAuth setup remains separate.

## Important limitations
- YouTube/Google may restrict sign-in inside embedded WebViews. Some videos can be unavailable due to age, region, copyright, account or embedding restrictions.
- HTML5 playback is supported inside the WebView, but background playback, downloading and bypassing YouTube Premium restrictions are not implemented.
- This source has not been compiled or tested on a physical Android device in this environment. Build and playback must be verified in Android Studio on the target device.
