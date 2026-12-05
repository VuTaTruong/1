# VutaRide 1.8.0 — JetAudio-style Audio Lab (DSP phase)

## Design direction
An original dark Hi-Fi control surface inspired by desktop/mobile music-player ergonomics: compact transport card, signature presets, precision EQ, effect toggles, readable frequency/gain labels, and persistent controls. No jetAudio artwork, code, or proprietary DSP is copied.

## Implemented in this source revision
- `VutaDspAudioProcessor.kt`: app-owned Media3 PCM processor inserted through `DefaultRenderersFactory` and `DefaultAudioSink`.
- Independent software peaking-EQ filters with selectable 10-band and 20-band layouts; each active band has its own biquad state per channel and user-adjustable gain from -12 to +12 dB.
- Separate X-Bass low-frequency peaking enhancement centered near 78 Hz, adjustable from 0–6 dB and independent of the EQ sliders.
- Crystalizer-style harmonic exciter using controlled high-frequency extraction and soft saturation/blending.
- Linked AGC with attack/release envelope tracking and gain smoothing, followed by a soft-knee peak limiter.
- Preamp control, Power Bass / Bass + Treble / Vocal Clear / Hi-Fi Original curves, persistent user settings.
- Optional Android Virtualizer for X-Wide-like widening and optional small-room PresetReverb. These two remain device/session-dependent Android effects.
- New Audio Lab UI in the Music screen with 10/20-band selector, per-band sliders, preamp, X-Bass, Crystalizer, AGC/Limiter, X-Wide, and Reverb.
- Existing library scanning, document picker, playlist playback, notification/media session, and ride-related code paths were left outside the audio changes.

## DSP notes and limits
- The software EQ, X-Bass, Crystalizer, AGC, and limiter process decoded PCM inside Media3; they are not Android `Equalizer`/`BassBoost`/`LoudnessEnhancer` wrappers.
- The processor supports PCM 16-bit and float PCM. Encoded passthrough is not processed; output still depends on decoder, Android audio route, DAC, speaker/headphone response, and system volume policy.
- AGC is a linked peak-envelope controller with gain smoothing, not a broadcast loudness-normalization standard. It can change dynamics; disable it when preserving original mastering dynamics is preferred.
- Crystalizer is a restrained harmonic-exciter approximation, not jetAudio's proprietary algorithm. Strong settings may increase harshness.
- X-Wide and Reverb use Android platform effects and may vary or be ignored on some devices/routes, especially Bluetooth.
- A limiter reduces digital peak clipping but cannot prevent every analogue/hardware overload or guarantee safe listening levels.

## Suggested starting profile
- Headphones: Power Bass, X-Bass around 1.5–2.5 dB, Crystalizer low/on by taste, AGC on, Reverb off; compare X-Wide both ways.
- Phone speaker: reduce X-Bass and the lowest EQ bands if the speaker rattles; avoid aggressive bass boost because a small driver cannot reproduce deep sub-bass.
- Keep preamp negative when using several positive EQ bands to preserve headroom.

## Validation status
Source changes and archive integrity can be checked here. This environment has no Android SDK/Gradle installation, so Android compilation, APK installation, device-route testing, and physical listening tests have **not** been completed. Build in Android Studio and test 16-bit/float PCM, 10/20-band switching, route changes, seek/track transitions, Bluetooth, and clipping before release.
