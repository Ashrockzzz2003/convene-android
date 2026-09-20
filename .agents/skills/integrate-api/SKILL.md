---
name: integrate-api
description: >-
  Integrate a Convene backend API into the Android app (Retrofit DTOs, Http*
  service, AccessRules gating, ApiHandler errors, mock flag, journeys). Use when
  wiring a new endpoint, reading an API handoff, replacing mocks with HTTP, or
  adding login/venue/staff/status/transport API clients.
---

# Integrate Convene API

Wire one API mount at a time against the live backend. Prefer `.agents/handoffs/*`
as the contract; keep mocks behind `USE_MOCK_API`.

## When this skill applies

- New or expanded HTTP client for an existing service interface
- Replacing mock data with live list/detail/CUD
- Auth/session, ACL, or error-handling changes tied to API work

## Workflow (do in order)

Copy and track:

```
API integration:
- [ ] 1. Read handoff + backend contract
- [ ] 2. DTOs + Retrofit interface on shared NetworkModule
- [ ] 3. Http*Service via ApiHandler (not AuthException)
- [ ] 4. Hilt bind behind USE_MOCK_API; keep Mock*Service
- [ ] 5. Map DTOs → domain; AccessRules for UX only
- [ ] 6. Unit/MockWebServer journeys for success + key errors
- [ ] 7. Live e2e against running API (required before done)
```

### 1. Contract

1. Read the matching file under `.agents/handoffs/` (and dependencies, e.g. login before venue).
2. Confirm base URL, envelope, auth cookie, permissions, and seeded org IDs.
3. Scope **one mount** (e.g. `/venue`). Do not pull in sibling APIs “while you’re here.”

### 2. Network surface

1. Add request/response DTOs under `data/remote/` with `@Serializable` + `@SerialName` for snake_case.
2. Add Retrofit API on the existing `Retrofit` / `OkHttpClient` / `SessionCookieJar` from `NetworkModule`.
3. Every call returns `Response<ApiEnvelope<T>>`. Unwrap only through `ApiHandler`.

### 3. Service + DI

1. Keep the existing `*Service` interface.
2. Implement `Http*Service` that:
   - calls Retrofit
   - uses `api.unwrap(...)` / `api.runCatching { ... }`
   - maps DTOs → domain models
3. Bind in `AppModule` with `@UseMockApi` (same pattern as auth/venue).
4. Default: `USE_MOCK_API=false`. Instrumented tests override via `TestApiFlagsModule`.

### 4. ACL + UI

1. Gate tabs/buttons with `AccessRules` (UX mirror of `roles.yaml`).
2. Still handle `ApiFailure.Forbidden` / other `ApiException`s — **API is authority**.
3. Surface `failure.userMessage` in ViewModels (see SignIn / Hub).

### 5. Tests (both layers)

1. **MockWebServer** unit/journey: happy path + auth failure / 403 / empty body as relevant.
2. **Live e2e (required):** with backend up, exercise the real flow end-to-end and confirm it works. Do not mark the integration done on mocks alone.

Details: [e2e-checklist.md](e2e-checklist.md).

---

## Do's

- **Do** send `Content-Type: application/json` on every request (including GET).
- **Do** use cookie session `convene_session` via `SessionCookieJar` (not Bearer tokens).
- **Do** unwrap with `ApiHandler`; map failures by **kind → code → HTTP**.
- **Do** parse nested `error.description.message` (not a flat `error.message` only).
- **Do** keep `AuthException` for mock OTP / local validation only.
- **Do** mirror new backend error kinds/codes into `ApiErrorCatalog` when catalogs change.
- **Do** derive org/vertical context from memberships + `OrgCatalog` (seeded UUIDs).
- **Do** leave missing related fields empty/default until their handoff lands.
- **Do** force `USE_MOCK_API=true` in androidTest; keep production default live.
- **Do** verify Secure cookies over cleartext HTTP (`allowSecureOverHttp` in debug).
- **Do** always run a live e2e pass against the real API before calling the work done.

## Don'ts

- **Don't** treat every non-200 as `AuthError.Unknown` / `InvalidCredentials`.
- **Don't** collapse `ERR_KIND_UNAUTHORIZED` (session) with `ERR_KIND_AUTH_FAILED` (credentials).
- **Don't** invent client-only error parsing per service — extend `ApiHandler`.
- **Don't** use AccessRules as a substitute for server enforcement (still expect 403).
- **Don't** add a second OkHttp/Retrofit stack or a second cookie jar.
- **Don't** put secrets or session tokens in `BuildConfig` / logs.
- **Don't** redesign unrelated UI while wiring data.
- **Don't** ship on MockWebServer green alone — live API e2e is mandatory.
- **Don't** enable mock mode by default for debug builds used against the local API.

---

## Best practices

### Envelope & errors

```text
Success: { "data": { ... }, "error": null }
Failure: { "data": null, "error": { "type", "code", "description": { "message" }, ... } }
```

- Discriminators: `ApiErrorKind` (`type`) first, then `ApiErrorCode` (`code`), then HTTP status.
- Many 401/403 bodies still use `ERR_CODE_DEF_INTERNAL` — **kind wins**.
- Network/`IOException` → `ApiFailure.Network` via `ApiHandler.wrap`.

### Mapping

- Snake_case JSON → `@SerialName`; ignore unknown keys (`Json { ignoreUnknownKeys = true }`).
- Domain models stay UI-friendly; keep API DTOs in `data/remote`.
- Org-scoped list endpoints: vertical members **must** pass `org_id`; super/general may omit.

### Layering

| Layer | Responsibility |
| --- | --- |
| `AccessRules` | UX visibility (tabs, buttons) |
| `Http*Service` | Transport + DTO map |
| `ApiHandler` | Envelope unwrap + typed failures |
| ViewModel | Show `ApiException.failure.userMessage` |

### Slice discipline

- One handoff / mount per change set.
- Prefer extending existing patterns (`HttpAuthService`, `HttpVenueService`) over new abstractions.
- If backend behavior disagrees with the handoff (e.g. login 500 instead of 401), note it and map what the server actually returns; don’t paper over with wrong UX.

---

## Live e2e (non-negotiable)

Before finishing any API integration:

1. Backend running locally (Postgres often on **5433** in this setup).
2. App pointed at live API (`USE_MOCK_API=false`, emulator base `http://10.0.2.2:8080/api/v1`).
3. Sign in with seeded creds when session is required (`admin@gmail.com` / `admin123`).
4. Exercise the new happy path **and** at least one failure (bad creds, forbidden, or not found).
5. Confirm cookie survives to the next authenticated call when applicable.

If live e2e cannot run (backend down), say so explicitly and leave the task incomplete — do not claim success from unit tests only.

Full checklist: [e2e-checklist.md](e2e-checklist.md).

---

## Quick file map

| Concern | Location |
| --- | --- |
| Handoffs | `.agents/handoffs/` |
| Network / DTOs / APIs | `data/remote/` |
| Error catalog + handler | `api/` |
| UX ACL | `access/AccessRules.kt` |
| Org UUID map | `data/remote/OrgCatalog.kt` |
| Mock vs HTTP | `di/AppModule.kt`, `di/ApiFlagsModule.kt` |
| Test mock override | `androidTest/.../TestApiFlagsModule.kt` |
