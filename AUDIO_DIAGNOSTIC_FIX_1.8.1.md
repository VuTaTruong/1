# VutaRide 1.8.1 — Music stability and library UX patch

## Source-level findings
- The previous AGC used a very fast gain smoother and a wide gain range (0.42x–2.4x). This can audibly pump the music between loud and quiet passages.
- The default Power Bass curve, X-Bass, and enabled AGC could stack substantial low-frequency and dynamic processing.
- The custom PCM processor already supported float PCM, but the renderer factory explicitly disabled float output.
- The MediaStore library query and LazyColumn were present in the supplied source. A missing on-device list therefore cannot be attributed to removed list code; runtime permission, device media indexing, and device testing remain necessary.

## Changes in 1.8.1
- Slowed and narrowed the AGC gain control: 80 ms envelope attack, 900 ms release, 120 ms gain smoothing, and a conservative 0.82x–1.18x gain range.
- Changed the clean startup profile to Hi-Fi Original / flat EQ, no X-Bass, no Crystalizer, AGC off, no virtualizer, no reverb, and 0 dB preamp.
- Enabled float output in Media3 where supported; the PCM processor retains 16-bit fallback support.
- Added a reset-to-clean-default action that resets the persisted Audio Lab preferences and live DSP state.
- Added a song information dialog. Tapping a library row opens details; the play action selects and starts that song. The explicit play icon remains available.
- Kept the MediaStore scan, document picker, playlist, notifications, and ride-related source paths intact.

## Important validation status
This is a source patch, not a verified APK. Android SDK / Gradle are unavailable in this environment, and no physical device or audio output is attached. Build with Android Studio and test:
1. Android 13+ READ_MEDIA_AUDIO permission and Android 12-and-earlier storage permission.
2. Empty library, rescanning after adding songs, and document-picker imports.
3. Tap-to-view, choose-and-play, previous/next, and playlist transitions.
4. PCM 16-bit and float output, wired headphones, Bluetooth, phone speaker, and route changes.
5. Compare AGC off/on and verify there is no audible pumping or clipping.
