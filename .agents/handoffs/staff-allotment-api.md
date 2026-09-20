# Handoff: Staff Allotment API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp` (local API)  
**Depends on:** [login-api.md](login-api.md), [venue-api.md](venue-api.md), [acl-routing.md](acl-routing.md)  
**Goal:** Wire HTTP for polymorphic staff tasks (who owns work on an entity). Keep a `StaffAllotmentService` (or similar) interface; mocks behind `USE_MOCK_API`. MVP target: **venues** only (transport uses the same mount with `target_type=transport_request`).

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/staff-allotment-api.md` (login + venue + ACL already work). Integrate staff allotments against `/api/v1/staffallotment`. Multiple tasks per entity are allowed. List by venue / org / target / `mine=true`; POST always creates (required `title`, optional `description`); patch reassign/title/description/status; delete removes one task. Client sends `user_id`; server resolves `org_member`. Gate write UI with `staff.write` (vertical admin / general / super — members are read-only). Do not implement nested `/venue/:id/staff` or status updates in this slice.

---

## Environment

Same as login / venue:

| Item | Value |
| --- | --- |
| Base URL (emulator) | `http://10.0.2.2:8080/api/v1` |
| Header | `Content-Type: application/json` on every request |
| Envelope | `{ "data", "error" }` |
| Auth | Cookie `convene_session` |

### Seeded orgs (assignee must be active `org_member` of `org_id`)

| slug | org_id |
| --- | --- |
| hall | `0198c2d1-0000-7000-8000-000000000001` |
| food | `0198c2d1-0000-7000-8000-000000000007` |
| … | see [venue-api.md](venue-api.md) |

Dev admin: `admin@gmail.com` / `<seed-password>` (platform admin). For create, seed admin as food `org_member` if missing (see smoke section).

---

## Product model

- **Staff allotment** = a **task** on a target entity (title + optional description + assignee + status/times).
- **Many allotments per** `(target_type, target_id)` — same assignee may appear more than once (e.g. two shifts).
- Assignee is always an **`org_member`**. Client sends **`user_id`**; API stores `org_member_id`.
- Polymorphic: `target_type` + `target_id`. Supported: `venue`, `transport_request`, `accommodation_pool`, `accommodation_room`, `event`, **`poster`** (lineage id; org = pr).
- Optional `venue_id` for Hub filters. When `target_type=venue`, server sets `venue_id` = `target_id`. When `target_type=poster` and venue linked, server may fill `venue_id` from the poster head.
- **`title` required** on create; non-empty if sent on patch.
- **`description` optional** (nullable).
- **POST always inserts** — no upsert-by-target.

---

## Endpoints

Mount: **`/api/v1/staffallotment`** (no hyphen — Go package / routegen constraint).  
ACL paths in backend: `/staffallotment`.

| Method | Path | Permission | Notes |
| --- | --- | --- | --- |
| GET | `/staffallotment` | `staff.read` | Filters below |
| POST | `/staffallotment` | `staff.write` | Always create (insert) |
| GET | `/staffallotment/{id}` | `staff.read` | Detail |
| PATCH | `/staffallotment/{id}` | `staff.write` | Reassign / title / description / status / times |
| DELETE | `/staffallotment/{id}` | `staff.write` | Remove one task |
| GET | `/staffallotment/health` | none | No session |

### List query params

At least one of:

| Param | Behavior |
| --- | --- |
| `org_id` | All allotments for that org |
| `target_type` + `target_id` | **All** tasks for that entity (0..n) |
| `venue_id` | Allotments linked to that venue |
| `mine=true` | Allotments where principal is the assignee (`org_member`) |

`target_type` and `target_id` must be set together.

### Create — `POST /staffallotment`

```json
{
  "org_id": "0198c2d1-0000-7000-8000-000000000007",
  "target_type": "venue",
  "target_id": "<venue-uuid>",
  "user_id": "<assignee-user-uuid>",
  "venue_id": null,
  "title": "Food court lead",
  "description": "Optional notes for this shift",
  "status": "upcoming",
  "start_at": null,
  "end_at": null
}
```

- `title` is **required** (non-empty).
- `description` is optional.
- `user_id` must be an **active** member of `org_id` or API returns invalid request.
- Default `status` if omitted: `"upcoming"`.
- Always creates a **new** row (multiple titles/tasks on the same venue are fine).

### Success DTO (`data` for get/create/patch; list wraps `allotments`)

```json
{
  "id": "uuid",
  "org_id": "uuid",
  "org_member_id": "uuid",
  "target_type": "venue",
  "target_id": "uuid",
  "venue_id": "uuid",
  "title": "Food court lead",
  "description": "optional or omitted",
  "status": "upcoming",
  "start_at": null,
  "end_at": null,
  "created_at": "RFC3339",
  "updated_at": "RFC3339"
}
```

**List `data`:** `{ "allotments": [ /* DTOs */ ] }`

### Patch — `PATCH /staffallotment/{id}`

At least one of: `user_id`, `venue_id`, `title`, `description`, `status`, `start_at`, `end_at`.  
If `title` is sent, it must be non-empty.

### Delete — `DELETE /staffallotment/{id}`

```json
{ "deleted": true }
```

---

## ACL UX ([acl-routing.md](acl-routing.md))

| Action | Permission | Who |
| --- | --- | --- |
| List / get | `staff.read` | admin + member on that org; general/super |
| Create / patch / delete | `staff.write` | **admin** on that org; general/super — **not** member |

Hide assign/edit/delete unless `canOnOrg("staff.write", orgId)`.

---

## Android mapping suggestions

| UI need | API |
| --- | --- |
| Tasks on venue detail | `GET …?target_type=venue&target_id={venueId}` → show **list** |
| Hub “my shifts” | `GET …?mine=true` |
| Assign picker | Send selected user’s `user_id` + venue’s `org_id` + required `title` |
| Show assignee | Map `org_member_id` / keep `user_id` client-side after create if directory not ready |

If there is no staff directory API yet, use known user ids (e.g. current user / seeded admin) for MVP assign.

---

## Suggested work order

1. Confirm login + venue detail work.
2. `HttpStaffAllotmentService`: list by venue (many), create, patch, delete.
3. Venue detail: show **task list**; admin-only add/edit/clear per row.
4. Optional: `mine=true` on Hub profile.
5. Manual: login → food venue → two POSTs different titles → list returns 2 → patch description → delete one.

### Smoke curls (host; cookie from login)

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
ORG=0198c2d1-0000-7000-8000-000000000007
VENUE=<venue-uuid>
USER=0198c2d0-0000-7000-8000-000000000042   # admin user id

# ensure admin is food org_member (once)
# docker exec … INSERT INTO org_member …

curl -sS -b /tmp/cj "${HDR[@]}" -d "{\"org_id\":\"$ORG\",\"target_type\":\"venue\",\"target_id\":\"$VENUE\",\"user_id\":\"$USER\",\"title\":\"Lead A\"}" \
  "$BASE/staffallotment"
curl -sS -b /tmp/cj "${HDR[@]}" -d "{\"org_id\":\"$ORG\",\"target_type\":\"venue\",\"target_id\":\"$VENUE\",\"user_id\":\"$USER\",\"title\":\"Lead B\",\"description\":\"evening\"}" \
  "$BASE/staffallotment"
curl -sS -b /tmp/cj "${HDR[@]}" \
  "$BASE/staffallotment?target_type=venue&target_id=$VENUE"
# expect allotments length 2
```

---

## Backend source of truth

- `convene-platform/internal/models/staffallotment/models.go`
- `convene-platform/internal/controller/staffallotment/routes.go`
- `convene-platform/config/acl/routes.yaml` (`/staffallotment`)
- `convene-platform/db/pgschema/staff_allotment.sql`

Related: [venue-api.md](venue-api.md), [status-update-api.md](status-update-api.md), [transport-api.md](transport-api.md), [acl-routing.md](acl-routing.md)

---

## Out of scope

- Status updates (separate handoff)
- Nested `/venue/:id/staff`
- Staff directory / org invite APIs
- iOS
