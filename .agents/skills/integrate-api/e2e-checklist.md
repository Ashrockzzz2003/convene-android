# Live API e2e checklist

Use after MockWebServer / unit journeys are green. **Required** before marking an API integration done.

## Preconditions

- [ ] `convene-platform` on the expected branch is running
- [ ] Postgres reachable (often port **5433** in local setups)
- [ ] App `USE_MOCK_API=false` (default in `app/build.gradle.kts`)
- [ ] Base URL correct for target:
  - Emulator: `http://10.0.2.2:8080/api/v1`
  - Device on LAN: `http://<host-lan-ip>:8080/api/v1`
- [ ] Cleartext / network security config allows local HTTP in debug

## Session (if endpoint needs auth)

- [ ] Login with seeded user (dev admin: `admin@gmail.com` / `admin123`)
- [ ] `convene_session` cookie stored (`SessionCookieJar`; Secure-over-HTTP allowed in debug)
- [ ] Follow-up call (e.g. `/auth/me` or the new mount) succeeds with the cookie — not a fresh anonymous client

## Feature path

- [ ] Happy path for every new method (list / detail / create / patch / …)
- [ ] UI reflects real payload (names, ids, empty defaults for deferred fields)
- [ ] AccessRules-gated actions: allowed role can act; denied role sees no control **and** API would 403 if forced
- [ ] At least one real error path:
  - bad login → credential failure message
  - missing session → unauthorized / signed-out behavior
  - forbidden write → user-facing forbidden message
  - unknown id → not-found message

## Errors

- [ ] Failure UI shows `ApiFailure.userMessage` (from nested `description.message` when present)
- [ ] No silent swallow of `ApiException` on write paths
- [ ] Network down / server stopped → network-style message (not “incorrect password”)

## Done when

- [ ] Live happy path verified on device or emulator
- [ ] Live failure path verified
- [ ] Unit/MockWebServer coverage still passes
- [ ] Handoff “out of scope” items left untouched

If the API is unreachable, report blocker and stop — do not substitute MockWebServer for this checklist.
