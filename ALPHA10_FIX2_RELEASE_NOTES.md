# VutaRide 5.6.0 Alpha 10 FIX 2

- Fixed Android API compatibility in AntiTampering: RoleManager service lookup and role checks now run only on Android 10 (API 29) and newer.
- Android 8.0/8.1 (API 26-27) and Android 9 (API 28) report the call-screening and SMS roles as unavailable without attempting to access RoleManager.
- Preserved the existing app features and dependencies.
- Version: 5.6.0-alpha10-fix2 (versionCode 90).

Validation performed: ZIP integrity and static source checks. A Gradle build, Android Lint run, and device launch test were not performed in this environment.
