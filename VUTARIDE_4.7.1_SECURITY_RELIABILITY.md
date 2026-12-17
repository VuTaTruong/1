# VutaRide 4.7.1 — WebView Security & Reliability

## Scope
Incremental hardening on top of 4.7.0. This update intentionally avoids changing the app ID, local database schema, ride-tracking service, music playback engine, DSP preferences, Bluetooth flows, and backup archive format.

## Implemented
- Added `WebViewSecurityPolicy` to validate geolocation origins before the Android location permission can be granted to a web page.
- Only HTTPS origins on `google.com` or its subdomains may request location in the in-app Maps WebView. Lookalike domains, arbitrary sites, HTTP origins, credential-bearing URLs, and non-standard ports are rejected.
- Changed WebView mixed-content handling to `MIXED_CONTENT_NEVER_ALLOW`, preventing HTTPS pages from silently loading HTTP subresources.
- Added JVM unit tests for allowed and rejected origin cases.
- Added `junit:junit:4.13.2` for local unit tests and `:app:lintDebug` to CI before APK assembly.
- Updated app version to `4.7.1` / versionCode `64`; retained `applicationId=com.vutaride.app`.

## Deliberately unchanged
- JavaScript, DOM Storage, and third-party cookies remain enabled for Google Maps compatibility.
- Global cleartext policy remains unchanged in this incremental update because the in-app browser currently accepts user-entered HTTP URLs. A future network-policy migration should route HTTP pages to an external browser and then disable cleartext for the app after compatibility testing.
- No database migration was introduced; existing ride history and profile data remain on the same schema and paths.

## Verification performed
- Static review of WebView geolocation callback, mixed-content setting, Gradle version values, test source, and CI task sequence.
- The pure Kotlin security policy was compiled independently with the installed Kotlin compiler and exercised against allowed and rejected URL cases.
- XML parsing, ZIP integrity, and repository-level consistency checks were run after packaging.

## Not yet verified
- Full Android Gradle build, APK installation, Android lint output, and real-device behavior remain unverified because this environment has no Gradle installation or Android SDK.
- Real Google Maps geolocation should be checked on a device, including redirect behavior and location permission denial/revocation.
