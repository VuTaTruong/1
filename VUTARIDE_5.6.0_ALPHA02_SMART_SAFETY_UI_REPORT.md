# VutaRide 5.6.0 Alpha 02 — Smart Safety UI

- `versionCode`: 80
- `versionName`: `5.6.0-alpha02`

## Delivered in this iteration
- Added a Smart Safety panel to the existing An toàn screen.
- Added explicit Android Call Screening role request on Android 10+; role state is refreshed on resume.
- Added user-initiated, on-device SMS scam heuristic analysis using `SmsScamAnalyzer`.
- Shows score, level, rule explanations and extracted URLs.
- Includes clear warnings that heuristic scores do not prove fraud/safety and that SMS content is not uploaded.
- Keeps the existing ride safety/SOS screen and its behavior in place.

## Scope and limitations
- No automatic SMS reading or SMS permissions were added.
- No automatic call blocking switch was added in this UI; call handling continues to follow the existing `SpamPolicy` preferences and lists.
- The call screening role only grants Android permission to deliver screening requests; it does not guarantee that a device/OEM supports every behavior identically.
- This feature does not redirect SIM calls to arbitrary phone numbers.

## Verification
- Source-level integration only in this environment.
- Android Gradle build, Kotlin compilation, unit tests, lint, emulator and physical-device tests remain outstanding because Android SDK/Gradle tooling is not available here.
