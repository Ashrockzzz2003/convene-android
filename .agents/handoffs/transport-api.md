# Handoff: Transport API → Android (independent pickup + drop legs)

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` (local Docker / hosted)  
**Breaking:** single `status` / flat pickup fields replaced by nested `pickup` / `drop` legs.

## Kickoff (paste into Android-scoped Agent)

> Read `.agents/handoffs/transport-api.md`. Rebuild Transport UI against `/api/v1/transport` two-leg model. Each of `pickup` / `drop` is optional with its own `SCHEDULED → ALLOTTED → DONE` (or `CANCELLED`). Create needs ≥1 leg. Allot requires `leg` + `cab_type` (`COLLEGE`|`PRIVATE`). Mark DONE with `distance_km > 0` per leg. Can add/schedule drop long after pickup DONE via PATCH `schedule`. List filter `?status=OPEN|COMPLETED|CANCELLED` (legacy NEW/ALLOTTED map to OPEN). Keep `USE_MOCK_API`. Update DTOs, services, admin sheets, and journey tests.

---

## Product shapes

| Story | Legs |
| --- | --- |
| Pickup only | pickup … DONE; drop `null` |
| Drop only | pickup `null`; drop … DONE |
| Full loop | pickup DONE, later schedule drop → DONE |
| Cancel return | pickup DONE; drop CANCELLED |

Locations (off-campus / guest side): `AIRPORT` | `RAILWAY_STATION` | `GOOGLE_MAPS_URL`  
(`maps_url` required when location is `GOOGLE_MAPS_URL`)

Campus side (`campus_location` on each leg): `COLLEGE` | `AB3_FRONT_DESK` | `AB2_FRONT_DESK`  
- Guests cannot set it (omit from body → server stores `COLLEGE`)  
- Desk may set it; omit → `COLLEGE`

Pickup: `location` = collect guest · `campus_location` = drop on campus  
Drop: `location` = take guest · `campus_location` = collect on campus

---

## DTO

```json
{
  "id": "...",
  "derived_status": "OPEN",
  "guest_name": "...",
  "guest_email": "...",
  "notes": null,
  "pickup": {
    "status": "ALLOTTED",
    "location": "AIRPORT",
    "maps_url": null,
    "expected_at": "...",
    "cab_type": "COLLEGE",
    "fleet": {
      "registration_number": "...",
      "driver_name": "...",
      "driver_contact": "...",
      "car_model": "..."
    },
    "distance_km": null,
    "cancellation_reason": null
  },
  "drop": null,
  "staff_allotments": [],
  "latest_status": null,
  "created_at": "...",
  "updated_at": "..."
}
```

`derived_status`:

- `OPEN` — any present leg is `SCHEDULED` or `ALLOTTED`
- `COMPLETED` — every present leg is `DONE` or `CANCELLED`
- `CANCELLED` — all present legs cancelled

Active self request = any leg `SCHEDULED`/`ALLOTTED`.

---

## Create

`POST /transport/new` (desk) or `POST /transport/self`

```json
{
  "guest_name": "Guest",
  "guest_email": "g@example.com",
  "notes": null,
  "pickup": {
    "location": "AB3_FRONT_DESK",
    "maps_url": null,
    "expected_at": "2026-09-27T10:00:00Z"
  },
  "drop": null
}
```

---

## Allot

`POST /transport/{id}/allot`

```json
{
  "leg": "pickup",
  "cab_type": "COLLEGE",
  "registration_number": "KL-01-AB-1234",
  "driver_name": "Ravi",
  "driver_contact": "+91…",
  "car_model": "Innova"
}
```

Leg must be `SCHEDULED` or `ALLOTTED` (re-allot).

---

## Patch

`PATCH /transport/{id}` — always include `"leg": "pickup"|"drop"`.

**Schedule / add leg later** (e.g. drop after pickup DONE):

```json
{
  "leg": "drop",
  "schedule": {
    "location": "AIRPORT",
    "expected_at": "2026-09-30T18:00:00Z"
  }
}
```

**Mark DONE** (requires km):

```json
{ "leg": "pickup", "status": "DONE", "distance_km": 42.5 }
```

**Cancel:**

```json
{ "leg": "drop", "status": "CANCELLED", "cancellation_reason": "guest changed plans" }
```

**Clear allotment** (back to SCHEDULED, clears fleet/cab on that leg):

```json
{ "leg": "pickup", "status": "SCHEDULED" }
```

Cannot mutate a `DONE` leg (except no-op). Cannot allot via PATCH.

---

## List

`GET /transport?status=OPEN` — filter by `derived_status`.  
Legacy `NEW`/`ALLOTTED`/`SCHEDULED` → treated as `OPEN`; `DONE` → `COMPLETED`.

---

## Android checklist

- [x] Replace flat `status` / `pickupLocation` / `fleet` with nested `pickup`/`drop`
- [x] Create sheet: optional pickup + optional drop chips (≥1)
- [x] Location chips include AB2/AB3 front desk
- [x] Allot sheet: pick leg + cab type COLLEGE/PRIVATE
- [x] Done action: enter km for that leg
- [x] “Schedule drop” on pickup-DONE cards
- [x] List tabs: OPEN / COMPLETED (derived)
- [x] Update mocks + `HttpApiJourneyTest`
- [x] Staff allotment / statusupdate targets unchanged (`transport_request`)

**Android status:** Integrated. Queue is per-leg (Upcoming = SCHEDULED/ALLOTTED sorted by time, “No drop booked” for pickup-DONE requests; History = DONE/CANCELLED). List is fetched unfiltered and split client-side.

**Guest self-service:** Built (`GuestHomeScreen` / `GuestTripViewModel` / `GuestBookingSheet`). Accounts with no desk membership land on it. `GET /transport/self` drives the view (quiet reload on resume + every 45 s while a trip exists); `POST /transport/self` books. `PATCH /transport/self` lets the guest add a missing leg, move or rebook a SCHEDULED/CANCELLED leg, and cancel a SCHEDULED leg. On **ALLOTTED** legs, guests use `POST /transport/self/change-request` (`CANCEL`|`RESCHEDULE` + message + optional `proposed_schedule`) and `DELETE …/change-request?leg=` to withdraw; the leg stays ALLOTTED until the desk PATCH/allots. Each leg DTO may include `change_request`. Backend fix needed: in `config/acl/routes.yaml` the `/transport/self` rules must sit above `/transport/:id` (first-wins), otherwise guests get 403.

## Out of scope

Finance rate tables, iOS, auto-km from maps.

---

## Guest change-of-plans (rev `convene-api-00009-67p`)

`POST /transport/self/change-request` — ALLOTTED only; replaces any open request on that leg:

```json
{ "leg": "pickup", "intent": "CANCEL"|"RESCHEDULE", "message": "…", "proposed_schedule": { … } }
```

`DELETE /transport/self/change-request?leg=pickup` — withdraw.

Desk `PATCH` (status/schedule) or `allot` clears that leg’s open `change_request`.
