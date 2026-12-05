# VutaRide 1.8.3 Hi-Fi Ultra — DSP upgrade notes

Base: VutaRide 1.8.2 Hi-Fi Professional (itself based on the supplied 1.8.1 source).
Target profile: car audio, balanced/reference listening, local and streaming sources.

## DSP changes
- Kept the existing Media3 playback path and `VutaDspSettings.apply(...)` API so the current playback service and UI continue to drive the processor.
- Added a 5 ms per-channel PCM look-ahead delay for transient control.
- Added stereo-linked peak gain control with fast attack and 120 ms release, using a conservative -1 dBFS internal ceiling.
- Retained the existing 4x linear inter-sample peak estimate; it is explicitly an estimate and is not advertised as standards-certified true-peak measurement.
- Added conservative automatic preamp headroom based on the largest positive EQ boost and enabled X-Bass boost.
- Preserved biquad delay state when EQ coefficients are rebuilt, reducing discontinuity risk during setting changes.
- Smoothed preamp changes over approximately 20 ms.
- Kept AGC and Crystalizer optional; reference/balanced listening should leave both off unless the listener prefers them.
- Kept EQ, X-Bass, PCM16/float handling and the existing ExoPlayer/DefaultAudioSink integration.

## Compatibility scope
Only `VutaDspAudioProcessor.kt`, app version metadata, and upgrade documentation were changed. MainActivity, MusicPlaybackService, RideDatabase, RideTrackingService, SensorGattManager, manifest and existing resources are retained from 1.8.2.

## Validation status
Source/archive integrity can be checked locally. This environment does not contain the Gradle wrapper or a Gradle installation, Android SDK build environment, car head unit, or audio loopback measurement rig. Therefore APK compilation, device playback, latency, THD+N, frequency response and audible A/B performance remain unverified. The 5 ms DSP delay is additional processing latency and must be checked on the target car head unit.
