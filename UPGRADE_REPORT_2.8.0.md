# VutaRide 2.8.0 – Family Safety & Background Tracking

## Android
- Version 2.8.0 / versionCode 36.
- Reuses the existing location Foreground Service; adds a 20-second GPS-fix watchdog, immediate GPS-provider-off notification, and recovery notice when fixes resume.
- Live location upload now runs from the foreground service at a maximum interval of 15 seconds, not from the Compose screen lifecycle.
- Session UUID is created before starting the service and survives UI recreation.
- Bearer token is encrypted with AES-GCM using an Android Keystore key.
- On ride completion, local sharing is disabled and a persistent WorkManager job asks the server to revoke every active share for that session, retrying transient failures.
- Cloud screen supports named family contacts, individual share-link creation, listing links, manual revocation, and viewing access logs.

## Server
- Keeps 2.7 endpoints compatible.
- Adds family contacts (name + phone/email label), session share listing, per-link revoke, stop-session revoke, and access-log APIs.
- Access log records viewer page opens with timestamp, user-agent, and a one-way hash of the remote IP; location polling does not inflate the page-open count.
- Existing SQLite databases are migrated in place with new share metadata columns.
- Contact names/destinations are recipient-management metadata, not identity verification. Share URLs remain bearer links: anyone holding a valid URL can view the session until expiry/revocation.

## Permissions and operational limits
- Location recording uses Android location Foreground Service with persistent notification. Android 13+ notification permission is requested at app launch.
- Android may still stop location access if the user force-stops the app, revokes location permission, disables location services, or the OS/OEM imposes restrictions.
- GPS loss alert threshold: 20 seconds without an accepted fix.
- Background network delivery requires internet and an active Android process; the service retries on later GPS fixes but this version does not maintain a durable offline upload queue.
- Automatic server-side share revocation is queued in WorkManager and retries transient failures when connectivity returns. The app disables local sharing immediately; until the server confirms revocation, a previously issued link may remain valid until its configured expiry.
- The server remains optional. Without a configured HTTPS server and bearer token, local GPS recording and the other local features continue to work; family live links and server access logs are unavailable.

## Validation
- `node --check server/src/index.js` passed.
- ZIP integrity and XML parsing checked after packaging.
- Android Gradle/APK build and real-device background GPS tests were not run in this environment; do not treat this ZIP as a verified APK.
