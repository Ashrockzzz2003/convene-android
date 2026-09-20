# Handoff: Hosted backend (Cloud Run + Neon) → Android / iOS

**For:** Mobile / frontend agents in `android/convene` and `ios/convene`  
**Backend:** `convene-platform` on Cloud Run  
**Depends on:** Existing domain handoffs (`login-api`, `poster-api`, `procurement-api`, …) — this note only changes **where** the API lives and prod-specific gotchas.

---

## Kickoff (paste into a new mobile-scoped Agent chat)

> Read `.agents/handoffs/hosted-backend.md`. Point the app at the hosted Convene API (`https://convene-api-u4i6xemyda-uc.a.run.app/api/v1/`). Keep cookie session auth (`convene_session`). Demo password for **all** seeded users: `<seed-password>` (platform admin `admin@gmail.com`). Neon Object Storage URLs are already public HTTPS — do **not** rewrite hosts for emulator. Platform admin approve on poster/procurement/bill **supersedes** remaining mandatory stages in one call. Prefer a build flavor or `BuildConfig` override for hosted vs local `10.0.2.2:8080`.

---

## Base URL

| Env | Base |
| --- | --- |
| **Hosted (prod-like)** | `https://convene-api-u4i6xemyda-uc.a.run.app/api/v1/` |
| Local emulator (unchanged) | `http://10.0.2.2:8080/api/v1/` |
| Local iOS sim | `http://127.0.0.1:8080/api/v1/` |

Android today defaults to emulator local in `app/build.gradle.kts` (`API_BASE_URL`). Add a `hosted` / `debugHosted` field or override so QA can hit Cloud Run without editing code by hand.

Trailing slash: Retrofit base should end with `/` (existing `NetworkModule` already normalizes).

---

## Auth

| Item | Detail |
| --- | --- |
| Mechanism | HttpOnly cookie `convene_session` (same as local) |
| Cookie flags (hosted) | `Secure; SameSite=None` — required for HTTPS cross-site |
| Login | `POST /auth/login` `{"email","password"}` |
| Demo password | **`<seed-password>`** for every seeded account |
| Platform admin | `admin@gmail.com` |
| Vertical admin | `{slug}.admin@example.com` (`org_role=admin`) — hall, transport, accommodation, pr, design, finance, food, sponsor |
| Vertical member | `{slug}.member@example.com` (`org_role=member`) |
| `/auth/me` | Needs cookie jar, **not** Bearer from `session.identifier` |

OkHttp / URLSession must persist cookies for the Cloud Run host. Clear cookies on logout.

---

## Media (Neon Object Storage)

| Item | Detail |
| --- | --- |
| Provider | Neon Object Storage (S3-compatible), not local RustFS |
| URLs | Presigned HTTPS on `*.storage.*.aws.neon.tech` (or similar) |
| Emulator | **No** `localhost` → `10.0.2.2` rewrite for hosted media |
| Host header | Hosted URLs are signed for their real host — use as returned |
| Expiry | Still ~5 minutes; refresh attachment/download endpoints as today |

Keep the existing presigned OkHttp / FileProvider path; only disable the emulator host rewrite when `API_BASE_URL` is HTTPS Cloud Run.

---

## ACL + approvals (prod behavior)

| Role | Behavior |
| --- | --- |
| Platform admin (`is_platform_administrator`) | ACL bypass on all known permissions |
| Approve poster / procurement / bill | Platform admin may act on **named or open** mandatory slots; **one approve skips remaining mandatory stages** and closes the case |
| Reject | Still closes the whole case immediately |
| Vertical / finance admins | Unchanged stage rules (open slot or named assignee) |

UI: keep `AccessRules.canActOnFinanceReview` / poster review gates; platform admin already returns true for act-on-stage.

Stable vertical org IDs (from ACL seed):

| Slug | ID |
| --- | --- |
| `hall` | `0198c2d1-0000-7000-8000-000000000001` |
| `transport` | `0198c2d1-0000-7000-8000-000000000002` |
| `accommodation` | `0198c2d1-0000-7000-8000-000000000003` |
| `pr` | `0198c2d1-0000-7000-8000-000000000004` |
| `finance` | `0198c2d1-0000-7000-8000-000000000006` |
| `food` | `0198c2d1-0000-7000-8000-000000000007` |

---

## Demo data (already seeded on hosted Neon)

Backend ran `just reset-demo` + `just seed-demo` against this API. Expect roughly:

- 3 venues, 3 events  
- 3 transport requests  
- 2 accommodation pools / 3 rooms / allotments  
- Posters: DRAFT / IN_REVIEW / APPROVED  
- Procurements + bills: DRAFT / IN_REVIEW / APPROVED each  
- Staff users + allotments + status updates  

Re-seed (backend repo): `just reset-demo && just seed-demo`

---

## Smoke checklist (mobile)

1. Set base URL to hosted `…/api/v1/`  
2. Login any seeded user with password `<seed-password>` (e.g. `admin@gmail.com`) → cookie stored  
3. `GET /auth/me` → platform admin  
4. Finance / PR lists load seeded rows  
5. Open a bill/poster attachment — image/PDF loads without Host rewrite  
6. Platform admin **Approve** on an `IN_REVIEW` bill → status becomes `APPROVED` in one tap  

---

## Out of scope for this handoff

- Changing route shapes (still the domain handoffs)  
- Turning off `USE_MOCK_API` globally (do that per feature as today)  
- CI/CD for the API (manual `just api-deploy` on backend)

---

## Backend contacts

| Item | Value |
| --- | --- |
| GCP project | _(not documented in this repo)_ |
| Service | `convene-api` · `us-central1` |
| Neon org | `org-dry-heart-23406400` · project `convene` |
| Deploy | `convene-platform`: `./deployment/scripts/deploy-api.sh` / `just api-deploy` |
| Runbook | `convene-platform/deployment/README.md` |
