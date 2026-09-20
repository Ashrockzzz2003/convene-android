# Handoff: Accommodation (Stay) API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp`  
**Depends on:** [login-api.md](login-api.md), [acl-routing.md](acl-routing.md), [staff-allotment-api.md](staff-allotment-api.md), [status-update-api.md](status-update-api.md)  
**Goal:** Replace `MockAccommodationService` with HTTP for pools → rooms → bed allotments + guest self me/request. Staff tasks and status timelines use the shared mounts.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/accommodation-api.md`. Integrate Stay against `/api/v1/accommodation`. Map pools/rooms/bed allotments → existing models. Desk: list/create pools, room CRUD, bed allot with `guest_email`. Guest: `GET /me`, `POST /request`. Staff assign → `POST /staffallotment` with `target_type=accommodation_pool|accommodation_room`. Timeline → `/statusupdate` same targets. Gate with `accommodation.*` perms. Keep `USE_MOCK_API`.

---

## Environment

| Item | Value |
| --- | --- |
| Base URL (emulator) | `http://10.0.2.2:8080/api/v1` |
| Mount | **`/accommodation`** (ACL was renamed from `/acc`) |
| Org slug / id | `accommodation` / `0198c2d1-0000-7000-8000-000000000003` |
| Auth | Cookie `convene_session` |
| Header | `Content-Type: application/json` always |

Dev admin: `admin@gmail.com` / `<seed-password>` (super). Bed-allot assignee must resolve via `guest_email` (autolink or provision).

---

## Concepts

| Term | Meaning |
| --- | --- |
| Pool | Hostel / guest house |
| Room | Unit under a pool (`capacity` = beds) |
| Bed allotment | Guest in a room (`guest_name` + `guest_email`) — **not** staff |
| Staff allotment | Tasks on pool/room via `/staffallotment` |
| Self | `NOT_REQUESTED` → `REQUESTED` → `ALLOTTED` |

Pool `status` is **derived**: `READY` / `FILLING_FAST` (≥70%) / `FULL`.

---

## Endpoints

| Method | Path | Permission |
| --- | --- | --- |
| GET/POST | `/accommodation/pool` | `pool.read` / `pool.write` |
| GET/PATCH/DELETE | `/accommodation/pool/{id}` | read / write / write |
| GET/POST | `/accommodation/pool/{id}/rooms` | `pool.read` / `room.write` |
| GET/PATCH/DELETE | `/accommodation/pool/{id}/rooms/{roomId}` | read / `room.write` |
| POST | `.../rooms/{roomId}/allot` | `allot` |
| PATCH/DELETE | `.../allot/{allotId}` | `allot` (notes-only patch) |
| GET | `/accommodation/me` | self |
| POST | `/accommodation/request` | self |

### Create pool

```json
{ "name": "North Residency", "location": "North campus · Gate 2" }
```

### Create room

```json
{
  "number": "N-101",
  "floor": "Ground floor",
  "room_type": "TWIN",
  "capacity": 2,
  "notes": "optional"
}
```

`room_type`: `SINGLE` | `TWIN` | `TRIPLE` | `DORMITORY` | `SUITE`.

### Bed allot

```json
{
  "guest_name": "Ananya Rao",
  "guest_email": "ananya@example.com",
  "notes": "optional",
  "check_in_at": "2026-09-21T14:00:00Z",
  "check_out_at": "2026-09-24T11:00:00Z"
}
```

- `check_in_at` / `check_out_at` **required**; `check_out_at` must be after `check_in_at`.
- Email normalized (lower/trim).
- Existing user → link `user_id`.
- New email → provision verified user; response may include **`provisional_password` once**.
- Rejects at capacity or duplicate email on same room.
- Cancels open self `REQUESTED` for that user.

PATCH allot: at least one of `notes`, `check_in_at`, `check_out_at`.

### Self

`GET /me` → `{ "state", "pool_name?", "room_number?", "allotment_id?", "check_in_at?", "check_out_at?" }`  

`POST /request` body (required):

```json
{
  "check_in_at": "2026-09-21T14:00:00Z",
  "check_out_at": "2026-09-24T11:00:00Z"
}
```

Creates `REQUESTED` with those stay dates.

### Pool / room DTO highlights

- Pool: `status`, `capacity`, `allotted_count`, `rooms[]`, `staff_allotments[]`, `latest_status?`
- Room: `available_beds`, `allotments[]`, `staff_allotments[]` (on room detail / room list)

List pools: `{ "pools": [ … ] }`  
List rooms: `{ "rooms": [ … ] }`

---

## Staff + status (shared mounts)

```text
POST /staffallotment
  org_id=<accommodation org>
  target_type=accommodation_pool|accommodation_room
  target_id=<uuid>
  user_id=<assignee>
  title=required
  description=optional

GET|POST /statusupdate
  target_type=accommodation_pool|accommodation_room
```

Pool/room GET already embeds `staff_allotments`.

---

## Android mapping

| UI / service | API |
| --- | --- |
| `fetchPools` | `GET /accommodation/pool` |
| `fetchPool` | `GET /accommodation/pool/{id}` |
| `saveRoom` | `POST` or `PATCH …/rooms` |
| `deleteRoom` | `DELETE …/rooms/{roomId}` |
| `assignGuest` | `POST …/allot` |
| `unassign` | `DELETE …/allot/{allotId}` |
| `fetchMyStatus` | `GET /me` |
| `requestStay` | `POST /request` |

---

## Smoke curls

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
# login → cookie jar
curl -sS -b /tmp/cj "${HDR[@]}" -d '{"name":"North Residency","location":"North campus"}' \
  "$BASE/accommodation/pool"
```

---

## Backend source of truth

- `internal/models/accommodation/models.go`
- `internal/controller/accommodation/routes.go`
- `db/pgschema/accommodation.sql`
- `config/acl/routes.yaml` (accommodation section)

---

## Out of scope

- Real email / notify
- Nested `/accommodation/.../staff`
- Gender policy, check-in/out
- iOS
