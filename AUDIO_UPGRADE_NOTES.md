# VutaRide 1.8.2 — Hi-Fi Professional (based on 1.8.1)

## Baseline and compatibility
- 1.8.1 is the direct source baseline. Existing Compose screens, Media3 playback service, local music library, ride database, GPS tracking, BLE sensor handling, and navigation flows are retained.
- Application version: 1.8.2 (versionCode 21).
- Existing 10/20-band EQ, X-Bass, Crystalizer, optional AGC, preamp, presets, Virtualizer, and PresetReverb remain available.

## 1.8.2 audio-engine changes
- Retains Media3 ExoPlayer and the app-owned PCM audio processor.
- Adds a stereo-linked peak protection stage that is independent of the optional AGC.
- Estimates inter-sample peaks using 4x linear interpolation between adjacent decoded samples. This is an oversampled peak estimate, not a standards-certified true-peak meter.
- Uses a -1.0 dBFS ceiling, immediate gain reduction, and an 80 ms smoothed release to reduce clipping while avoiding abrupt gain recovery.
- The limiter operates for both PCM 16-bit and PCM float output.
- AGC remains disabled by default and retains the 1.8.1 settings when enabled.
- Float output remains enabled where supported by Media3/Android; fallback behavior remains platform-dependent.

## Signal path
Decoded PCM → optional X-Bass → peaking EQ → preamp → optional Crystalizer → optional AGC → stereo-linked inter-sample peak protection → Android audio output. Android Virtualizer/Reverb remain optional platform effects and are device-dependent.

## Audio-quality notes
- The limiter is a safety stage, not a loudness enhancer. It may reduce gain on peaks above its ceiling.
- The 4x interpolation is a practical estimate; it is not equivalent to oversampling the entire signal path with a reconstruction-quality FIR filter.
- No EQ curve can guarantee a neutral response across different speakers, headphones, DACs, Bluetooth codecs, or Android audio routes.
- Encoded passthrough is not processed by the custom PCM DSP.

## Validation status
Source-level changes are included. This environment does not provide a confirmed Android SDK/Gradle build or a physical Android audio test rig; compile, install, playback-route, clipping, latency, and listening A/B tests remain required before production release.
