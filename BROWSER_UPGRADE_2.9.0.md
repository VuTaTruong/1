# VutaRide 2.9.0 – Multi-tab Browser

## Changes
- Replaces the YouTube-only screen with a general-purpose WebView browser.
- Address bar accepts HTTP(S) URLs, domain names, and search terms (Google search).
- Multiple independent WebView instances are retained as tabs.
- Tab switching hides inactive WebViews instead of removing/destroying them, intended to preserve page state and active media sessions while the app remains in the foreground.
- Add/close tabs, back/forward, reload, home, stop loading.
- YouTube remains the default home page (`https://m.youtube.com/`).

## Important limitations
- This does not guarantee YouTube playback when the app is backgrounded, the screen is locked, Android reclaims memory, or YouTube changes its playback policy.
- WebView-based browsing may behave differently from Chrome; some websites may block embedded browsers or require external authentication.
- Bookmark/history persistence and desktop-class browser features are not included in this iteration.
- No APK/device test is claimed. Build with Android Studio/Gradle and test tab switching, media playback, and memory use on a physical device.
