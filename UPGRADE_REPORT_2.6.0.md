# VutaRide 2.6.0 – Live Tracking & Cloud Sync

## Added
- New Đồng bộ screen for configuring an HTTPS location ingestion endpoint.
- Explicit opt-in switch; when enabled during an active ride, the app posts the latest GPS point and ride metrics every 15 seconds.
- Each ride gets a session UUID. Payload includes session_id, latitude, longitude, speed_kmh, distance_km, elapsed_seconds, recording and timestamp_utc.
- Basic HTTP response status is shown in the app.
- Endpoint is persisted locally; no default vendor server and no embedded API key.

## Important limitations
- This is foreground/app-active sharing, not guaranteed background tracking. The app process/UI must remain active and GPS points must be available.
- A receiving HTTPS backend is not included. The user/operator must deploy the endpoint, authenticate viewers, apply retention limits, and provide access controls.
- An optional Bearer token is sent in the Authorization header. It is held in app memory only and must be re-entered after app restart. Deploy an authenticated endpoint; never expose an unauthenticated public location endpoint.
- Cloud backup, YouTube Browser, local history, offline MBTiles and SOS behavior are retained from 2.5.0.
- Location data is sensitive: sharing is opt-in and can be disabled in the Đồng bộ tab.

## Build status
- Source-level changes and archive integrity checked.
- No Android SDK/Gradle build or physical-device test was available in this environment.
