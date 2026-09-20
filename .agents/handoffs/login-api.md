# Handoff: Login API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp` (local API)  
**Goal:** Wire real HTTP for **login** (+ optional session restore via `/auth/me`). Keep mocks behind a flag. Do not touch Venue in this slice.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/login-api.md` and integrate Login against the live Convene API. Keep the `AuthService` interface. Add OkHttp (or Ktor) with a cookie jar. Hilt-bind a real impl behind a debug/build flag so `MockAuthService` remains for offline/tests. Expand `User` to carry API fields (`id`, admin flags, `memberships`). MVP API has **no OTP on login** — map success to `Authenticated`; keep mock OTP only in mock mode. Do not implement venue, register, or password-reset against the API in this slice.

---

## Environment

| Item | Value |
| --- | --- |
| Base URL (emulator) | `http://10.0.2.2:8080/api/v1` |
| Base URL (device on LAN) | `http://<host-lan-ip>:8080/api/v1` |
| Cleartext | Required for local HTTP (debug `networkSecurityConfig`) |
| Header on **every** request | `Content-Type: application/json` (including GET) |
| Envelope | `{ "data": ..., "error": null \| { "type", "code", ... } }` |

Backend must be running locally (Postgres often on **5433** in this setup).

### Dev credentials

| Email | Password | Notes |
| --- | --- | --- |
| `admin@gmail.com` | `<seed-password>` | Platform super admin. Password must be **8–32** characters. |

User must be **email-verified + active** (seeded admin already is).

---

## Session cookie

Login sets:

- **Name:** `convene_session`
- **HttpOnly:** true  
- **Secure:** true (backend today)  
- **SameSite:** None  
- **Path:** `/`

**Android:**

1. OkHttp `CookieJar` so later calls send the cookie automatically.
2. `Secure=true` over plain `http://` may drop the cookie — if login “works” but `/auth/me` is 401, use a debug cookie store that re-attaches `convene_session`, or ask backend for `Secure=false` in `ENVIRONMENT=dev`.
3. JSON `session` has metadata only — **not** the raw token. Auth is cookie-based, not Bearer.

---

## Endpoints

### `POST /auth/login` — public

**Request**

```json
{ "email": "admin@gmail.com", "password": "<seed-password>" }
```

**Success `data`**

```json
{
  "user": {
    "id": "uuid",
    "email": "admin@gmail.com",
    "is_platform_administrator": true,
    "is_general_admin": false,
    "memberships": [
      { "org_id": "uuid", "org_slug": "hall", "role": "admin" }
    ]
  },
  "session": {
    "id": "uuid",
    "identifier": "string",
    "audience": "mobile",
    "idle_expires_at": "RFC3339",
    "expires_at": "RFC3339"
  }
}
```

Plus `Set-Cookie: convene_session=...`.

**Android mapping**

- `AuthService.login` → `AuthLoginResult.Authenticated` on success.
- Store user (incl. `memberships`) in app state — Venue handoff will need `org_id` later.
- Map auth failures to `AuthError.InvalidCredentials` / `Network` as appropriate.
- Server rejects passwords outside 8–32 chars.

### `GET /auth/me` — session required

**Success `data`**

```json
{ "user": { /* same user shape as login */ } }
```

Use on cold start if cookie still valid.

---

## Suggested work order

1. Network: OkHttp + CookieJar + envelope parser + debug base URL.
2. `HttpAuthService`: `login` + `me`.
3. Sign-in UI: API mode → real login; persist user + cookie.
4. Hilt flag: `USE_MOCK_API` → mock vs HTTP.
5. Smoke: emulator login as admin → `/auth/me` returns same user.

### Smoke curls (host)

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
curl -sS -c /tmp/cj "${HDR[@]}" -X POST "$BASE/auth/login" \
  -d '{"email":"admin@gmail.com","password":"<seed-password>"}'
curl -sS -b /tmp/cj "${HDR[@]}" "$BASE/auth/me"
```

---

## Backend source of truth

- `convene-platform/internal/models/auth/login.go`
- `convene-platform/internal/controller/auth/routes.go`
- `convene-platform/internal/controller/auth/ctrl_login.go`
- `convene-platform/internal/controller/auth/ctrl_me.go`
- `convene-platform/devtools/scripts/seed_platform_admin.sql`

---

## Out of scope

- Venue → [venue-api.md](venue-api.md)
- Staff / status → [staff-allotment-api.md](staff-allotment-api.md), [status-update-api.md](status-update-api.md)
- Register, email verification, logout UI (unless needed for testing)
- OTP / password recovery against API
- iOS
