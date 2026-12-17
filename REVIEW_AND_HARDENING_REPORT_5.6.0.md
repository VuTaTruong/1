# VutaRide 5.6.0 — Source review and hardening report

## Scope

Reviewed the supplied `VutaRide_5.6.0_SPORT_PERFORMANCE_2.0_SOURCE.zip` source tree, Android build configuration, manifest/component declarations, CI workflow, README/release metadata, and the presence of test sources. No existing feature was removed. In addition to documentation/build-metadata cleanup, this pass made two targeted UI/WebView reliability improvements described below.

## Corrections made in this pass

- Replaced the stale README headline (which identified Alpha 03 as current) with the actual `versionCode=92` / `versionName=5.6.0-alpha10-fix7` baseline.
- Documented the real toolchain, major feature areas, backup boundaries, SMS/MMS implementation limits and pre-release verification requirements.
- Updated the Gradle root project name to Alpha 10 Fix 7.
- Updated GitHub Actions workflow/job/artifact names from 5.4.0 to 5.6.0 Alpha 10 Fix 7 so build artifacts are not mislabeled.
- Increased the emergency-call, SOS-SMS and send-location quick-action touch height from 46 dp to 54 dp and made their labels slightly easier to read; retained all three actions and their existing colors/behavior.
- Hardened the Waze WebView with file/content access disabled, mixed-content blocking, Safe Browsing, a regular mobile user-agent, and explicit TLS/main-frame error handling. Added retry and external-Waze fallback actions so a blank/failed embedded page is not the only outcome.

## Source observations

- The app identity remains `com.vutaride.app`; `minSdk=26`, `targetSdk=35`, Java/Kotlin bytecode target 17.
- The manifest's declared Android components resolve to source classes, including `IncomingMmsReceiver` (declared in `IncomingSmsReceiver.kt`).
- XML resources and the Android manifest parse successfully.
- Ten JVM test source files are present, covering route math/navigation, GPS policy, WebView policy, voice routing, safety policy, file installation and selected SMS/quiet-schedule logic.
- `MainActivity.kt` is approximately 339 KB and `RideTrackingService.kt` approximately 54 KB. These are substantial maintenance hotspots; future refactoring should extract cohesive screens/controllers incrementally and retain regression tests rather than performing a risky one-shot rewrite.

## Known limitations / release risks retained transparently

- The source ZIP does not include the Gradle wrapper and this review environment has no installed Gradle or Android SDK. Therefore Kotlin/Android compilation, Android Lint, unit-test execution and APK assembly could not be performed here.
- No emulator or physical-device run was available. GPS accuracy/background behavior, Android 8–15 compatibility, WebView/map rendering, Bluetooth sensors, audio focus, emergency actions and Drive OAuth/restore still require device validation.
- Smart Safety SMS filtering is heuristic. It is not sender authentication and may produce false positives/negatives.
- MMS receipt is recorded, but full MMS decoding/media handling and a complete SMS/MMS conversation client are not implemented in this baseline. Dual-SIM, RCS, legacy SMS migration and delivery-state edge cases remain release gates.
- SMS/call-screening roles and permissions must be validated against each target Android version and the intended distribution channel's policy.
- The manifest currently enables cleartext traffic globally. Before production distribution, review whether any required endpoint still needs HTTP; if not, disable cleartext globally and ensure browser input is upgraded/rejected safely. Do not flip this blindly because the in-app general browser currently accepts `http://` URLs.
- The app requests sensitive capabilities (location, contacts, call log, SMS, microphone and Bluetooth). Before release, verify each permission is tied to a visible user-facing feature, request it just in time, explain its purpose, and test revocation/recovery.

## Required release gates

1. Run `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug` and `:app:assembleDebug` using JDK 17, Gradle 8.9 and Android SDK 35.
2. Install/upgrade over the previous app version and verify existing SQLite data, preferences and exported files remain intact.
3. Test GPS start/pause/resume/stop, process death/reboot recovery, notification behavior, route rerouting and map/WebView failures on physical devices.
4. Test SMS/call roles, allow/block precedence, multipart SMS, sender IDs, SIM variants, reboot, role revocation and fallback to the system messaging app. Confirm the user can recover messages and disable filtering.
5. Test emergency dialing/SOS, location sharing expiry/revocation, audio focus/background playback, Bluetooth reconnect, and Drive backup/restore.
6. Resolve the global cleartext-traffic decision and review privacy disclosures/data retention before production release.

## Verification performed in this pass

- ZIP extraction and source-tree inspection.
- XML parse of all Android XML resources and manifest.
- Static checks of manifest component-to-source declarations, source/resource references and version metadata.
- Review of the CI workflow's Gradle version and task sequence.

**Status:** source review and metadata consistency improved; application build and runtime correctness remain unverified until CI/Android Studio and device tests pass.
