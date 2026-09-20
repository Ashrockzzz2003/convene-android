# Handoff: Transport API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp`  
**Depends on:** [login-api.md](login-api.md), [acl-routing.md](acl-routing.md), [staff-allotment-api.md](staff-allotment-api.md), [status-update-api.md](status-update-api.md)  
**Goal:** Replace `MockTransportService` with HTTP for desk list/detail, fleet allot, complete/cancel/re-enable, guest self book, notify persist. Staff assign + timeline use the separate mounts.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/transport-api.md`. Integrate Transport against `/api/v1/transport`. Map DTOs → `CabTask` / `TransportFleetAssignment`. Desk: list (`?status=`), create via `POST /transport/new`, allot fleet `POST /{id}/allot`, patch DONE/CANCELLED/re-open. Guest: `GET|POST /transport/self` (one active NEW/ALLOTTED). Staff assign → `POST /staffallotment` with `target_type=transport_request`. Timeline → `/statusupdate` with same target. Gate with `transport.*` perms from ACL handoff. Keep `USE_MOCK_API`. Do not implement email delivery.

---

## Environment

| Item | Value |
| --- | --- |
| Base URL (emulator) | `http://10.0.2.2:8080/api/v1` |
| Mount | **`/transport`** |
| Header | `Content-Type: application/json` always |
| Auth | Cookie `convene_session` |
| Transport org_id | `0198c2d1-0000-7000-8000-000000000002` (`slug=transport`) |

Dev admin: `admin@gmail.com` / `<seed-password>` (super — bypasses ACL). Assignee for staff allotment must be active `org_member` of transport org.

---

## Lifecycle

```text
NEW ⇄ ALLOTTED → DONE
  ↘ CANCELLED ⇄ NEW | ALLOTTED
DONE is terminal.
```

- **Fleet allot / re-edit** = `POST /transport/{id}/allot` from `NEW`, `ALLOTTED`, or `CANCELLED` → `ALLOTTED`
- **Clear allotment** = `PATCH` `{ "status": "NEW" }` from `ALLOTTED` (clears fleet)
- **Re-open cancel** = `PATCH` `{ "status": "NEW" }` or `{ "status": "ALLOTTED" }` from `CANCELLED`
- **Staff assign** = `POST /staffallotment` `target_type=transport_request` (required `title`; multiple tasks per request OK; not nested under transport)
- **Timeline** = `POST /statusupdate` same target

---

## Endpoints

| Method | Path | Permission / access |
| --- | --- | --- |
| GET | `/transport` | `transport.read` — `?status=NEW\|ALLOTTED\|DONE\|CANCELLED` |
| GET | `/transport/{id}` | `transport.read` — includes `staff_allotments` (array) + `latest_status` |
| POST | `/transport/new` | `transport.request` — desk create |
| POST | `/transport/{id}/allot` | `transport.allot` |
| PATCH | `/transport/{id}` | `transport.allot` — status transitions |
| GET/POST | `/transport/{id}/notify` | `notify.read` / `transport.notify` |
| GET/POST | `/transport/self` | `self` — guest own active / create |
| GET | `/transport/health` | public |

### Create body (`/new` and `/self`)

```json
{
  "guest_name": "Meera S.",
  "guest_email": "meera@example.com",
  "notes": "optional",
  "pickup_location": "AIRPORT",
  "pickup_maps_url": null,
  "expected_at": "2026-09-21T10:00:00Z"
}
```

`guest_email` is **required on desk** `POST /transport/new` (normalized lower/trim).  
If that email already has a user → `requester_user_id` is linked.  
Else → API provisions a verified user (name = `guest_name`, random password) and returns `provisional_password` **once** on the create response.  
`/self` uses the session user’s email when `guest_email` is omitted.

### Allot body

```json
{
  "registration_number": "TN 09 AB 1234",
  "driver_name": "Kumar",
  "driver_contact": "+91 98765 43210",
  "car_model": "Innova"
}
```

### Patch body

```json
{ "status": "DONE" }
{ "status": "CANCELLED", "cancellation_reason": "Guest delayed" }
{ "status": "NEW" }
```

Cancel requires `cancellation_reason`.  
Re-enable from `CANCELLED` → `NEW` (clears fleet) or `ALLOTTED` (keeps fleet if present; otherwise call allot again).  
Clear allotment from `ALLOTTED` → `NEW` (clears fleet). Re-edit fleet while allotted via `POST …/allot` again.

### DTO (list/detail)

```json
{
  "id": "uuid",
  "org_id": "uuid",
  "status": "ALLOTTED",
  "requester_user_id": null,
  "guest_name": "Meera S.",
  "guest_email": "meera@example.com",
  "notes": "VIP",
  "pickup_location": "AIRPORT",
  "pickup_maps_url": null,
  "expected_at": "RFC3339",
  "fleet": {
    "registration_number": "…",
    "driver_name": "…",
    "driver_contact": "…",
    "car_model": "…"
  },
  "cancellation_reason": null,
  "staff_allotments": [
    { "id": "…", "org_member_id": "…", "title": "Pickup lead", "description": "optional", "status": "upcoming" }
  ],
  "latest_status": { "id": "…", "message": "…", "severity": "MEDIUM", "created_at": "…" },
  "provisional_password": "only-on-desk-create-when-user-was-provisioned",
  "created_at": "RFC3339",
  "updated_at": "RFC3339"
}
```

List: `{ "requests": [ … ] }`  
Self GET: `{ "request": null | DTO }`  
Self POST duplicate active → 400.

### Notify

```json
{ "audience": "END_USER", "subject": "optional", "message": "Your cab is allotted" }
```

`audience`: `END_USER` | `INVOLVED`. Email send is TODO — row is persisted only.

---

## Android mapping

| Domain | API |
| --- | --- |
| `CabTask.title` | Derive `"Cab request — {guest_name}"` |
| `pickupLocation` | `pickup_location` enum |
| `expectedAt` | parse `expected_at` → epoch ms |
| `fleet` | nested `fleet` |
| `assignFleet` | `POST …/allot` |
| `complete` / `cancel` | `PATCH` status |
| `submitCabRequest` | `POST /transport/self` |
| Status timeline screen | `/statusupdate?target_type=transport_request&target_id=` |
| Assign staff (if UI) | `/staffallotment` |

---

## ACL UX

| Action | Permission |
| --- | --- |
| Desk list/detail | `transport.read` |
| Desk create | `transport.request` |
| Allot / patch | `transport.allot` (admin; not member) |
| Notify write | `transport.notify` |
| Self | any authenticated session |

See [acl-routing.md](acl-routing.md).

---

## Smoke curls

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
# login → /tmp/cj
curl -sS -b /tmp/cj "${HDR[@]}" -d '{"guest_name":"Meera","guest_email":"meera@example.com","pickup_location":"AIRPORT","expected_at":"2026-09-21T10:00:00Z"}' \
  "$BASE/transport/new"
```

`pickup_location`: `AIRPORT` | `RAILWAY_STATION` | `GOOGLE_MAPS_URL` (requires `pickup_maps_url`).

---

## Backend source of truth

- `internal/models/transport/models.go`
- `internal/controller/transport/routes.go`
- `db/pgschema/transport.sql`
- `config/acl/routes.yaml` (transport section)

---

## Out of scope

- Real email / push
- Nested assign/status under `/transport/{id}/…`
- iOS
