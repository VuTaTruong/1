# VutaRide 2.8.1 – YouTube tab audio fix

- Keep the YouTube WebView composed while the user switches to other VutaRide tabs.
- Move the persistent YouTube screen outside the visible bounds while inactive, rather than removing it from the Compose tree.
- The WebView is no longer released/destroyed on an in-app tab change, so its current page and media session can continue.
- Returning to YouTube restores the same WebView instance and current page.

## Limitations

- Android lifecycle pause still pauses the WebView when the app itself is paused/stopped.
- YouTube's own website/account/device policies may still restrict playback in the background or with the screen locked. This fix addresses switching tabs inside VutaRide; it does not promise unrestricted YouTube background playback.
- Source-level structural checks passed. Gradle build and physical-device playback testing were not run in this environment.
