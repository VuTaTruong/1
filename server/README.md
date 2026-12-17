# VutaRide Live Server 2.8.0

Self-hosted receiver and expiring viewer links for the VutaRide Android app. Requires Node.js 20+ and HTTPS termination at a reverse proxy (Caddy/Nginx/managed hosting). Do not expose port 8080 directly to the public internet without HTTPS.

## Deploy

1. Copy `.env.example` to `.env`.
2. Set `PUBLIC_BASE_URL=https://your-domain` and `VUTARIDE_INGEST_TOKEN` to a random secret of at least 32 characters (`openssl rand -hex 32`).
3. Run `docker compose up -d --build` behind an HTTPS reverse proxy.
4. Configure the Android app endpoint as `https://your-domain/api/v1/locations` and enter the same bearer token.
5. Ensure the server has persistent storage for `/app/data` and backups.

## Create a time-limited viewer link

The VutaRide 2.8.0 Android client can create family contacts and individual viewer links directly from the Đồng bộ screen. For manual testing, use the API below:

```sh
curl -X POST 'https://your-domain/api/v1/sessions/SESSION_ID/share' \
  -H 'Authorization: Bearer YOUR_INGEST_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"expires_in_hours":12}'
```

The response contains a private URL. Anyone possessing it can view the latest location until expiry. Revoke with `POST /api/v1/share/TOKEN/revoke` and the bearer token. Keep the URL private.

## API

- `POST /api/v1/locations` – bearer-authenticated; accepts the VutaRide 2.6 JSON payload.
- `POST /api/v1/sessions/:sessionId/share` – bearer-authenticated; mints a viewer link valid 1–72 hours (default 12).
- `GET /api/v1/share/:token` – returns latest point for a valid link.
- `POST /api/v1/share/:token/revoke` – legacy bearer-authenticated revocation. New clients should revoke by `share_id` using `/api/v1/shares/:shareId/revoke`.
- `GET /healthz` – health check.

## Security and operational notes

- Use HTTPS, strong random bearer secret, firewall, and restricted server access.
- Viewer tokens are random 256-bit values; only SHA-256 hashes are stored. Viewer links are bearer credentials: anyone with the link can see the location.
- Location points are limited to 20,000 per session and stale points are pruned after 30 days. Back up and protect the SQLite volume.
- This starter is intended for a small self-hosted deployment. For production at scale, add user accounts, audit logs, database encryption/managed PostgreSQL, automated retention jobs, abuse monitoring, and a privacy/consent workflow.
- Android 2.8.0 sends live locations from its location Foreground Service while it is running. Delivery still depends on Android permissions, network availability and OS/OEM behavior. Viewer page polls every 15 seconds and uses OpenStreetMap embed; map display requires internet access.


## 2.8.0 family access API

All management endpoints below require `Authorization: Bearer <VUTARIDE_INGEST_TOKEN>` and HTTPS:

- `GET /api/v1/contacts` – list active named family recipients.
- `POST /api/v1/contacts` – JSON `{ "name": "...", "destination": "phone or email label" }`.
- `DELETE /api/v1/contacts/:id` – deactivate a recipient.
- `POST /api/v1/sessions/:sessionId/share` – JSON `{ "expires_in_hours": 12, "contact_id": "optional-contact-id" }`; returns `share_id` and viewer URL.
- `GET /api/v1/sessions/:sessionId/shares` – list links, expiry, revoke state, page-open count and latest page-open time.
- `POST /api/v1/shares/:shareId/revoke` – revoke one link.
- `POST /api/v1/sessions/:sessionId/stop` – revoke every active link for a completed ride.
- `GET /api/v1/shares/:shareId/access-logs` – recent viewer page opens (timestamp and user-agent; remote IP is stored only as a one-way hash).

The contact list is a recipient address book, not identity verification. Viewer URLs are bearer links: anyone who receives or forwards a valid URL can view the ride until it expires or is revoked. Keep links private. The Android app disables local sharing at ride end and requests session-wide revocation; if the phone is offline, the server may not receive that request.

### cPanel note

This server can run on cPanel only when the hosting provider enables **Setup Node.js App** (Node.js 20+) and permits a persistent writable SQLite data directory plus native `better-sqlite3` installation. Upload the `server/` directory as the app root, install production dependencies from `package.json`, set the environment variables from `.env.example`, and configure the host's HTTPS domain/reverse proxy to the Node app. Some shared hosts block native modules or long-running Node processes; in that case this package will not run reliably on that cPanel plan. Do not expose the app over plain HTTP.
