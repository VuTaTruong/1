# VutaRide 5.6.0 Alpha 10 Fix 1

## Fixes from supplied build diagnostics
- Added a Compose `rememberCoroutineScope()` in `RouteMapScreen`, where asynchronous offline-map import/listing, route calculation, fuel-station lookup and deletion actions use `scope.launch`.
- Added a Compose `rememberCoroutineScope()` in `CloudShareScreen`, where contact/share refresh and management actions use `scope.launch`.
- Replaced the missing app resource `R.drawable.ic_call` in the blocked-call notification with the Android platform call icon `android.R.drawable.sym_action_call`. This also removes the cascading unresolved notification-builder call reported by the Kotlin compiler.
- Bumped versionCode to 89 and versionName to 5.6.0-alpha10-fix1.

## Validation status
- Source-level checks performed against the exact compiler diagnostics.
- ZIP integrity checked after packaging.
- A Gradle compile and device test have NOT been run in this environment. Build this source in Android Studio/CI to confirm.
