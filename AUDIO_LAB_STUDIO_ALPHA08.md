# VutaRide 5.6.0 Alpha 08 — Audio Lab Studio

- Added a 512-point Hann-window FFT analyzer with 24 logarithmic spectrum bands.
- Added live RMS and sample-peak telemetry from decoded PCM before DSP processing.
- Added device EQ snapshot slots for Car, Headphone, Bluetooth Speaker, and DJ. First tap saves the current 31-band curve; next tap recalls it.
- Preserved Alpha 07 Graphic EQ, Parametric EQ, DSP, playback, and Smart Safety source.

Meter readings are digital PCM dBFS estimates, not calibrated acoustic SPL. Spectrum and meters are available only while decoded audio is flowing.

Build/device validation remains required; no APK or hardware playback test is claimed.
