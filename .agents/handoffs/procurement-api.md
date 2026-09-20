# Handoff: Procurement & Billing API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp`  
**Depends on:** [login-api.md](login-api.md), [acl-routing.md](acl-routing.md)  
**Goal:** Wire procurements + nested bills with shared multi-approval (Finance admin → Vertical admin). Keep `USE_MOCK_API`.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/procurement-api.md`. Integrate against `/api/v1/procurement`. Create DRAFT with `vertical_org_id`; submit with `stage_assignees` (stage 0 = finance admin user, stage 1 = vertical admin unless proposer is that admin). Bills: multipart upload under `/{id}/bills`, then submit/approve on `/bill/{billId}`. Show `reviewers[]` chips (`kind` MANDATORY|OPTIONAL, `org_slug`, `role_name`, `stage`). Keep `USE_MOCK_API`.

---

## What’s live (backend)

| Area | Behavior |
| --- | --- |
| Mount | `/api/v1/procurement` |
| Finance org | slug `finance` / seed `0198c2d1-0000-7000-8000-000000000006` — resource `org_id` |
| Vertical | `vertical_org_id` on create (hall/transport/…) |
| Anyone propose | `member` has `procurement.write` + `bill.write` |
| Approval | Shared engine (`config/approval/policies.yaml`); stages are **org+role**, not magic keys |
| Order | Stage 0 finance admin must approve before stage 1 vertical admin finalizes |
| Skip | Vertical stage skipped when proposer already holds that org’s `admin` role |
| Bills | Nested upload; independent approval case (`bill_default`) |

---

## Environment

| Item | Value |
| --- | --- |
| Mount | **`/procurement`** |
| Finance org | `finance` |
| Content-Type | Always `application/json` except multipart bill upload |

---

## Endpoints

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/procurement` | List |
| POST | `/procurement` | Create DRAFT `{ vertical_org_id, title, description?, amount_cents?, venue_id?, event_id? }` |
| GET/PATCH | `/procurement/:id` | Detail / edit DRAFT |
| POST | `/procurement/:id/submit` | `{ stage_assignees: [{stage, user_id}], optional_reviewer_ids? }` |
| POST | `/procurement/:id/approve` \| `/reject` | Current open stage (or optional chip) |
| POST | `/procurement/:id/cancel` | |
| GET/POST | `/procurement/:id/comment` | |
| DELETE | `/procurement/:id/comment/:commentId` | |
| GET | `/procurement/:id/timeline` | |
| GET/POST | `/procurement/:id/bills` | List / multipart upload (`file`, optional `amount_cents`) |
| GET | `/procurement/bill/:billId` | |
| POST | `/procurement/bill/:billId/submit` | Same assignee body as procurement |
| POST | `/procurement/bill/:billId/approve` \| `/reject` | |
| DELETE | `/procurement/bill/:billId` | DRAFT only |

---

## Reviewer chips (DTO)

```json
{
  "reviewers": [
    {
      "user_id": "...",
      "name": "...",
      "kind": "MANDATORY",
      "org_slug": "finance",
      "role_name": "admin",
      "stage": 0,
      "status": "PENDING"
    }
  ],
  "review_summary": {
    "current_stage": 0,
    "mandatory_done": false,
    "finance_approved": false,
    "vertical_skipped": false
  }
}
```

Poster still exposes legacy chip kinds `PR_ADMIN`|`OPTIONAL` mapped from the same engine.

---

## ACL (UX mirror)

| Permission | Who |
| --- | --- |
| `procurement.write` / `bill.write` | member + admin (any org membership can propose) |
| `procurement.approve` | org `admin` / `general_admin` — must also be the assigned stage user (or hold org+role for open slots) |
| `procurement.read` / `bill.read` | members can read broadly for MVP |

---

## Out of scope

- Full finance ledger / double-entry
- Standalone `/bill` mount (use nested + `/procurement/bill/:id`)
