# VutaRide 5.4.0 lint fix6

## Fix
Added `app/lint.xml` to explicitly opt the Android Lint `UnsafeOptInUsageError`
check into `androidx.media3.common.util.UnstableApi`.

The project intentionally uses Media3 unstable APIs for its custom audio DSP,
renderer factory, and playback service. The supplied lint report showed 267
instances of this same opt-in issue across `MainActivity.kt`,
`VutaDspAudioProcessor.kt`, and `FitnessAccountScreen.kt`.

This is the project-wide opt-in mechanism documented by the lint diagnostic.
It does not change playback behavior or suppress unrelated lint checks.

## Remaining findings
The supplied report also contains 28 warnings (WebView JavaScript enablement,
obsolete SDK checks, unused resources, Compose state/offset recommendations,
and launcher icon suggestions). They are not included in this targeted fix.
