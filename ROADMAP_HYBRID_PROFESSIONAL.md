# VutaRide Hybrid Professional — implementation roadmap

## Product decisions
- Hybrid offline/online: local-first recording remains fully usable without a network.
- Preserve the current visual identity, Compose screens, navigation, and existing workflows.
- Cloud sync is opt-in and must never block GPS recording or local history access.
- No backend endpoint, authentication provider, or cloud vendor is assumed. Those require deployment credentials and a separately reviewed server contract.

## Delivery sequence

### Foundation (this source package: 1.7.0)
- Keep existing UI and tracking flows.
- Move accepted GPS sample writes from the location callback to a single-thread serialized writer.
- Flush queued GPS writes before finalizing a ride and before service teardown.
- Upgrade SQLite schema to v3 with a durable sync outbox and APIs to fetch, complete, and retry operations.
- Record ride create/update/delete mutations in the same database transaction as the local mutation.

### 1.8 — Tracking and data reliability
- Stream GPX export from a database cursor rather than retaining every location in memory.
- Add instrumentation tests for pause/resume, process death, reboot recovery, and database migrations.
- Persist optional sensor samples and calculate supported metrics only when sensor data exists.
- Move BLE ownership to a lifecycle-safe service/repository and validate against real CSC/HR hardware.

### 1.9 — Hybrid account and synchronization
- Agree on backend API, identity provider, account deletion/export policy, and conflict semantics.
- Add WorkManager-based retry with network constraints, exponential backoff, idempotency keys, and per-account isolation.
- Encrypt credentials with Android Keystore; use TLS only; never upload location history without explicit consent.
- Add sync status, pause/resume, selective sync, and conflict recovery without changing the existing main UI.

### 2.0 — Professional operations
- Add server-side account/device management, backup/restore, observability, support diagnostics, and admin tooling.
- Add privacy controls, retention/deletion workflows, crash reporting consent, and release signing pipeline.
- Complete automated tests, Android version matrix, battery/performance profiling, accessibility and security review.

## Acceptance gates
- Existing v1/v2 local databases migrate without losing rides or track points.
- Offline recording, history, GPX import/export, BLE, and music remain available.
- GPS callback performs no synchronous database I/O.
- Ride finalization drains queued samples before exporting/finalizing.
- Sync outbox mutation is atomic with local ride mutation; retries are idempotent on the server.
- Cloud features are not marked complete until a real backend and authenticated end-to-end tests exist.

## Current limitations
This package provides the local sync queue foundation only. It does not include a cloud backend, sign-in, or a network sync worker. A backend contract and deployment environment are prerequisites for those features. Physical-device validation is required for GPS, BLE, reboot, media playback, and Android background restrictions.
