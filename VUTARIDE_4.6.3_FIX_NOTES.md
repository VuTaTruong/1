# VutaRide 4.6.3 – Browser loading and Music tab layout

## Browser (priority fix)
- Permit cleartext HTTP pages in WebView in addition to HTTPS. HTTPS remains the preferred URL scheme when a user enters a bare domain.
- Keep HTTP/HTTPS navigation inside the embedded WebView, including the legacy URL callback used by older WebView implementations.
- Keep application schemes delegated to Android handlers when an appropriate app is available.
- Enable mixed-content compatibility for sites that still load legacy HTTP subresources.
- Route free-text searches to ordinary Google Search; the Google Maps home page remains the browser home, and maps.google.com is normalized to Google Maps.
- Report TLS certificate failures without bypassing certificate validation.

## Music
- Preserve playback, pause/resume, previous/next, device library, playlist, DSP presets, EQ, and effects.
- Keep the Music tab as a fixed page viewport. Scrolling is confined to the DSP settings panel and the track list so the full existing controls and long libraries remain accessible.

## Validation
- Source-level changes and ZIP structure were checked.
- This environment does not include a Gradle wrapper or installed Gradle, so an Android build and physical-device WebView test were not run. Open in Android Studio and run `:app:assembleDebug`; test HTTPS and HTTP websites, Google Maps, and music controls on the target device.
