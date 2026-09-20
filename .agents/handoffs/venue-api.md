# Handoff: Venue API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp` (local API)  
**Depends on:** [login-api.md](login-api.md) — session cookie must already work (`convene_session` after login).  
**Goal:** Replace mock venue **list/detail** with HTTP. Keep `VenueService` interface; mocks behind a flag. Do not redesign Hub beyond data wiring.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/venue-api.md` (and assume login/cookie from `.agents/handoffs/login-api.md` already works). Integrate Venue list + detail against the live API. Keep `VenueService`; add HTTP impl with the shared OkHttp client + cookie jar. Map API DTOs → existing `Venue` / `VenueDetail`; for fields the API does not return (events, counts, `latestStatusUpdate`), use empty/defaults until [status-update-api.md](status-update-api.md). Derive `venueType` from `org_id` via the seeded org map. Hide create/edit/delete unless user is platform or general admin. Do not implement staff allotments or transport in this slice (see separate handoffs).

---

## Environment

Same as login handoff:

| Item | Value |
| --- | --- |
| Base URL (emulator) | `http://10.0.2.2:8080/api/v1` |
| Header | `Content-Type: application/json` on every request |
| Envelope | `{ "data", "error" }` |
| Auth | Cookie `convene_session` from login |

### Seeded vertical orgs

| slug | org_id |
| --- | --- |
| hall | `0198c2d1-0000-7000-8000-000000000001` |
| transport | `0198c2d1-0000-7000-8000-000000000002` |
| accommodation | `0198c2d1-0000-7000-8000-000000000003` |
| pr | `0198c2d1-0000-7000-8000-000000000004` |
| design | `0198c2d1-0000-7000-8000-000000000005` |
| finance | `0198c2d1-0000-7000-8000-000000000006` |
| food | `0198c2d1-0000-7000-8000-000000000007` |
| sponsor | `0198c2d1-0000-7000-8000-000000000008` |

Dev admin: `admin@gmail.com` / `<seed-password>` (can list all orgs and CUD venues).

---

## Endpoints

Mount: `/api/v1/venue`  
Session required (except health).

| Method | Path | Permission | Notes |
| --- | --- | --- | --- |
| GET | `/venue` | `venue.read` | `?org_id=` (UUID), `?include_hidden=true` |
| GET | `/venue/{id}` | `venue.read` | Detail |
| POST | `/venue` | `venue.write` | Create — **general_admin / super only** |
| PATCH | `/venue/{id}` | `venue.write` | Partial update |
| DELETE | `/venue/{id}` | `venue.write` | Soft-hide |
| GET | `/venue/health` | none | No session |

### List — `GET /venue?org_id={uuid}`

- Vertical members **must** pass `org_id` for an org they belong to.
- Super / general admin may omit `org_id` to list everything.

**Success `data`**

```json
{
  "venues": [
    {
      "id": "uuid",
      "org_id": "uuid",
      "name": "Food Court A",
      "description": "optional",
      "meta": {},
      "is_hidden": false,
      "created_at": "RFC3339",
      "updated_at": "RFC3339"
    }
  ]
}
```

### Detail — `GET /venue/{id}`

Same shape as one list element (not wrapped in `venues`).

### Create — `POST /venue` (optional this slice; admin only)

```json
{
  "org_id": "0198c2d1-0000-7000-8000-000000000007",
  "name": "Food Court A",
  "description": "optional",
  "meta": null,
  "is_hidden": false
}
```

### Update — `PATCH /venue/{id}`

At least one of: `name`, `description`, `meta`, `is_hidden`.

### Food `meta` (org slug `food` only)

```json
{
  "menu": [
    {
      "date": "2026-09-20",
      "meals": [
        {
          "meal": "BREAKFAST|LUNCH|DINNER|SNACKS",
          "items": [
            { "name": "Veg thali", "description": "optional", "stall": "optional" }
          ]
        }
      ]
    }
  ]
}
```

Other orgs: `meta` null / freeform.

---

## Android model mapping

Existing `Venue` has `venueType`, `latestStatusUpdate`, counts. API has **`org_id`** and core fields only.

| Domain field | Source |
| --- | --- |
| `id`, `name`, `description` | API |
| `venueType` | Map `org_id` → slug (table above) → `VenueType` (`food` → `FOOD`, …) |
| `latestStatusUpdate` | Placeholder until [status-update-api.md](status-update-api.md) |
| counts | `0` |
| `VenueDetail.events` | Empty list |

`fetchUpcomingEvents()`: keep mock or return empty until events API exists.

**ACL UX:** hide create/edit/delete unless `is_platform_administrator || is_general_admin`.

---

## Suggested work order

1. Confirm login handoff done (cookie + user in app state).
2. `HttpVenueService`: list with `org_id` from Hub filter / memberships; get by id.
3. Map DTO → `Venue` / `VenueDetail`.
4. Hilt: same `USE_MOCK_API` flag as auth.
5. Optional: admin create/patch/delete.
6. Manual: login → list food org → open detail.

### Smoke curls (host; after login cookie)

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
# assume /tmp/cj from login-api.md
curl -sS -b /tmp/cj "${HDR[@]}" \
  "$BASE/venue?org_id=0198c2d1-0000-7000-8000-000000000007"
curl -sS -b /tmp/cj "${HDR[@]}" "$BASE/venue/health"
```

---

## Backend source of truth

- `convene-platform/internal/models/venue/venue.go`
- `convene-platform/internal/controller/venue/routes.go`
- `convene-platform/config/acl/routes.yaml` (venue section)
- `convene-platform/devtools/scripts/seed_acl_verticals.sql`

Prerequisite auth: [login-api.md](login-api.md)

---

## Out of scope

- Login / ACL implementation (separate handoffs)
- Staff allotments → [staff-allotment-api.md](staff-allotment-api.md)
- Status updates → [status-update-api.md](status-update-api.md)
- Transport / events
- iOS
