# VutaRide 4.2.1 – Music / YouTube navigation hotfix

## Root cause
The 4.1/4.2 navigation added a dedicated Motorcycle tab before Music. The bottom navigation indices therefore became Music=6 and YouTube=7. The persistent YouTube WebView visibility condition was not updated and still showed it at tab 6, covering the Music screen; tab 7 rendered an empty spacer.

## Fix
- Keep the existing `MusicScreen()` and `MusicPlaybackService` intact.
- Keep the existing `YouTubeScreen()` browser and its saved tabs/history/bookmarks intact.
- Show the persistent YouTube WebView only when `tab == 7`; keep it off-screen for all other tabs.
- Bump app version to 4.2.1 / versionCode 50.

## Expected behavior
- Music tab (index 6): displays the local music library/player and playback controls.
- YouTube tab (index 7): displays the YouTube browser and loads `https://m.youtube.com/`.
- Switching between tabs no longer overlays YouTube on top of the music player.

## Validation
Static source checks completed. Android Gradle build/device playback test was not run in this environment.
