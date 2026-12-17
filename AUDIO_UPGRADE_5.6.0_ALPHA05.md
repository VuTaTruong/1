# VutaRide 5.6.0 Alpha 05 – Hi-Fi / DJ Audio Upgrade

## Added
- Independent in-app playback level (0–100%) applied to the Media3 player. It is persisted and does not change Android's system media-volume setting.
- New DJ MAX sound profile with a shaped low-end/kick and upper-mid/high presence curve.
- DJ MAX enables the existing DSP crystalizer and AGC/limiter path, enables supported stereo virtualization, and keeps reverb off to avoid muddy bass.
- Existing EQ 10/20-band, X-Bass, preamp, profiles, playback service, local library, YouTube/WebView paths and Smart Safety code are retained.

## Important audio limits
- The app volume control is an independent attenuator from 0–100%, not a system-volume override and not a promise of gain above hardware maximum.
- Perceived loudness depends on source mastering, Android mixer, DAC, amplifier, speakers/headphones and their own limits.
- EQ boosts consume headroom; the existing DSP limiter/headroom path remains in use. Excessive SPL can damage hearing; avoid prolonged high-volume listening, especially while riding.
- DJ MAX is a software tone profile, not a physical subwoofer/amp upgrade. Actual sound quality and clipping must be A/B tested on target devices.

## Validation
- ZIP integrity and source-level static checks performed.
- Android Gradle build / Kotlin compilation and device playback not run in this environment; do not treat this as a verified release build.
