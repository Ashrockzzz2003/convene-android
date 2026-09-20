# Handoff: Event API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp`  
**Depends on:** [login-api.md](login-api.md), [acl-routing.md](acl-routing.md), [venue-api.md](venue-api.md), [staff-allotment-api.md](staff-allotment-api.md), [status-update-api.md](status-update-api.md), [transport-api.md](transport-api.md), [accommodation-api.md](accommodation-api.md)  
**Goal:** Replace `MockEventService` with HTTP for hub list/detail, speakers (with cab/stay logistics), gate roster + entries. Staff/status use shared mounts.

---

## Kickoff

> Read `.agents/handoffs/event-api.md`. Integrate Events against `/api/v1/event`. Map DTOs → `VenueEvent` / `HubEventItem` / entry models. CRUD events on hall venues; speakers with transport+accommodation status for organizers; registrations + gate entries (REGISTERED / AD_HOC). Staff → `/staffallotment` `target_type=event`. Timeline → `/statusupdate` same. Gate with `event.*`. Keep `USE_MOCK_API`.

---

## Environment

| Item | Value |
| --- | --- |
| Mount | **`/event`** (singular) |
| Org | `hall` / `0198c2d1-0000-7000-8000-000000000001` |
| Base | `http://10.0.2.2:8080/api/v1` |
| Auth | Cookie `convene_session` |

---

## Endpoints

| Method | Path | Perm |
| --- | --- | --- |
| GET/POST | `/event` | `event.read` / `event.write` |
| GET/PATCH/DELETE | `/event/{id}` | read / write |
| GET/POST | `/event/{id}/speaker` | read / write |
| PATCH/DELETE | `/event/{id}/speaker/{speakerId}` | write |
| GET/POST | `/event/{id}/registration` | read / write |
| GET/POST | `/event/{id}/entry` | `event.entry.write` |
| PATCH/DELETE | `/event/{id}/entry/{entryId}` | `event.entry.write` |

List filter: `GET /event?venue_id={uuid}` (use this instead of nested `/venue/:id/event` for now).

### Create event

```json
{
  "venue_id": "<hall-venue-uuid>",
  "name": "Opening Keynote",
  "description": "…",
  "start_at": "2026-09-21T10:00:00Z",
  "end_at": "2026-09-21T11:00:00Z",
  "poster_url": null
}
```

`speaker_count` is **derived** (not writable).

### Speakers

```json
{ "name": "Dr. Meera", "email": "meera@example.com", "title": "Keynote" }
```

Email normalized; user autolinked/provisioned. Detail / speaker list includes logistics:

```json
{
  "id": "…",
  "user_id": "…",
  "name": "…",
  "email": "…",
  "title": "Keynote",
  "transport": { "status": "ALLOTTED", "request_id": "…" },
  "accommodation": {
    "state": "ALLOTTED",
    "pool_name": "…",
    "room_number": "…",
    "check_in_at": "…",
    "check_out_at": "…"
  }
}
```

`transport.status`: `NONE` | `NEW` | `ALLOTTED`  
`accommodation.state`: `NOT_REQUESTED` | `REQUESTED` | `ALLOTTED`  

List events omits full `speakers[]` (only `speaker_count`); GET detail includes speakers + logistics.

### Registration + entry

Roster: `{ "name", "email", "organization?" }`  

Entry POST:
- `{ "kind": "REGISTERED", "registration_ids": ["…"], "gate_note?" }`
- `{ "kind": "AD_HOC", "attendee_name", "email?", "organization?", "gate_note?" }`

---

## Staff + status

```text
target_type=event, target_id=<event uuid>
org_id=<hall org>
```

Event GET embeds `staff_allotments` + `latest_status`. `status_summary` for Hub = latest status message or `""`.

---

## Android mapping

| Service | API |
| --- | --- |
| `fetchEvents` | `GET /event` |
| `fetchEvent` | `GET /event/{id}` |
| `fetchRegisteredAttendees` | `GET …/registration` |
| `fetchEntries` | `GET …/entry` |
| `addAdHocEntry` | `POST …/entry` AD_HOC |
| `addRegisteredEntries` | `POST …/entry` REGISTERED |
| `updateEntry` / `removeEntry` | PATCH / DELETE entry |
| Speakers (new UI) | `…/speaker` + logistics fields |

---

## Smoke

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
# login, pick hall venue_id
curl -sS -b /tmp/cj "${HDR[@]}" -d '{"venue_id":"…","name":"Keynote","start_at":"2026-09-21T10:00:00Z","end_at":"2026-09-21T11:00:00Z"}' \
  "$BASE/event"
```

---

## Backend source of truth

- `internal/models/event/models.go`
- `internal/controller/event/routes.go`
- `db/pgschema/event.sql`

## Out of scope

Notify send, finance nested, pricing, writing cab/stay from event UI, iOS.
