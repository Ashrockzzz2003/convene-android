# Handoff: Status Update API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp` (local API)  
**Depends on:** [login-api.md](login-api.md), [venue-api.md](venue-api.md), [acl-routing.md](acl-routing.md)  
**Also used by:** [transport-api.md](transport-api.md), [accommodation-api.md](accommodation-api.md), [event-api.md](event-api.md)  
**Goal:** Wire HTTP for polymorphic **timeline** notes on entities via `/api/v1/statusupdate`. Keep a `StatusUpdateService` interface; mocks behind `USE_MOCK_API`.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/status-update-api.md`. Integrate status updates against `/api/v1/statusupdate`. List/create by `target_type`+`target_id` for venue, transport_request, accommodation_pool, accommodation_room, event, and poster (lineage id). Create MANUAL notes; patch/delete only MANUAL rows. Treat `AI_GENERATED` as read-only. Gate write with `status.write` on the entity’s org. Do not implement AI generation or nested `/:entity/:id/status-updates`.

---

## Environment

| Item | Value |
| --- | --- |
| Base URL (emulator) | `http://10.0.2.2:8080/api/v1` |
| Mount | **`/statusupdate`** |
| Header | `Content-Type: application/json` always |
| Auth | Cookie `convene_session` |

---

## Supported `target_type` values

| `target_type` | Org | Resolve `org_id` |
| --- | --- | --- |
| `venue` | venue’s `org_id` | `GET /venue/{id}` |
| `transport_request` | transport | `0198c2d1-0000-7000-8000-000000000002` |
| `accommodation_pool` | accommodation | `0198c2d1-0000-7000-8000-000000000003` |
| `accommodation_room` | accommodation | same |
| `event` | hall | `0198c2d1-0000-7000-8000-000000000001` |
| `poster` | pr | `0198c2d1-0000-7000-8000-000000000004` — `target_id` = **lineage id** |

Create rejects unknown `target_type`. Entity must exist for the chosen type.

Android enum mapping:

| `StatusTargetType` | API `target_type` |
| --- | --- |
| `VENUE` | `venue` |
| `EVENT` | `event` |
| `TRANSPORT` | `transport_request` |
| `ACCOMMODATION_POOL` | `accommodation_pool` |
| `ACCOMMODATION_ROOM` | `accommodation_room` |
| `POSTER` | `poster` |

---

## Endpoints

| Method | Path | Permission |
| --- | --- | --- |
| GET | `/statusupdate` | `status.read` — `org_id` **or** `target_type`+`target_id` |
| POST | `/statusupdate` | `status.write` — creates `source=MANUAL` |
| GET | `/statusupdate/{id}` | `status.read` |
| PATCH | `/statusupdate/{id}` | `status.write` — **MANUAL only** |
| DELETE | `/statusupdate/{id}` | `status.write` — **MANUAL only** |

### Create

```json
{
  "org_id": "0198c2d1-0000-7000-8000-000000000003",
  "target_type": "accommodation_pool",
  "target_id": "<pool-uuid>",
  "message": "Check-in desk open",
  "category": "ACCOMMODATION",
  "severity": "LOW"
}
```

Defaults: `category=INFO`, `severity=LOW`, `source=MANUAL`.

**Category:** `INFO` | `WARNING` | `BLOCKER` | `FINANCE` | `ACCOMMODATION` | `TRANSPORT`  
**Severity:** `LOW` | `MEDIUM` | `HIGH` | `CRITICAL`

### List

`GET /statusupdate?target_type=event&target_id={uuid}` — newest first.  
`data`: `{ "updates": [ … ] }`

### Enrichment on domain GETs

| Resource | Field |
| --- | --- |
| Venue / event / pool detail | `latest_status` |
| Room detail | `latest_status` (when loaded with staff) |
| Transport request | (timeline via this mount) |

---

## ACL UX

| Action | Permission |
| --- | --- |
| List / get | `status.read` |
| Create / patch / delete | `status.write` on that org |

Hide edit/delete when `source == "AI_GENERATED"`.

---

## Smoke curls

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
HALL=0198c2d1-0000-7000-8000-000000000001
ACC=0198c2d1-0000-7000-8000-000000000003

# event
curl -sS -b /tmp/cj "${HDR[@]}" -d "{\"org_id\":\"$HALL\",\"target_type\":\"event\",\"target_id\":\"$EID\",\"message\":\"Doors open\"}" \
  "$BASE/statusupdate"

# accommodation pool
curl -sS -b /tmp/cj "${HDR[@]}" -d "{\"org_id\":\"$ACC\",\"target_type\":\"accommodation_pool\",\"target_id\":\"$PID\",\"message\":\"Check-in desk open\",\"category\":\"ACCOMMODATION\"}" \
  "$BASE/statusupdate"
```

---

## Backend source of truth

- `internal/models/statusupdate/models.go`
- `internal/service/statusupdate/impl_create.go`
- `config/acl/routes.yaml` (`/statusupdate`)

Related: [venue-api.md](venue-api.md), [event-api.md](event-api.md), [accommodation-api.md](accommodation-api.md), [transport-api.md](transport-api.md), [staff-allotment-api.md](staff-allotment-api.md)

---

## Out of scope

- AI generation pipeline
- Nested `/:entity/:id/status-updates`
- Finance / procurement targets (not in API whitelist yet)
- iOS
