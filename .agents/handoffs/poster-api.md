# Handoff: Poster (PR) API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp`  
**Depends on:** [login-api.md](login-api.md), [acl-routing.md](acl-routing.md), [venue-api.md](venue-api.md), [event-api.md](event-api.md), [staff-allotment-api.md](staff-allotment-api.md), [status-update-api.md](status-update-api.md)  
**Goal:** Replace `MockPosterService` with HTTP. Propose/list from venue/event; PR desk list/detail/versions/artwork; **multi-approver mini-chips** (optional reviewers + mandatory PR-admin approval); workflow; staff + status. Keep `USE_MOCK_API`.

---

## Kickoff (paste into a new Android-scoped Agent chat)

> Read `.agents/handoffs/poster-api.md`. Integrate Posters against `/api/v1/poster`. Path `{id}` = **lineage id**. Propose/list from venue/event; versions + artwork `download_url`. **Multi-approver chips:** optional reviewers via `POST …/reviewer`; show `reviewers[]` as mini chips (`PENDING`/`APPROVED`/`REJECTED`, kind `PR_ADMIN`|`OPTIONAL`). Poster becomes `APPROVED` only after a **PR admin** (`poster.review`) approves; optional approve/reject is chip-only. `review_summary.pr_admin_approval_required` always true. Staff/status `target_type=poster`. Keep `USE_MOCK_API`.

---

## What’s live (backend)

| Area | Behavior |
| --- | --- |
| Mount | `/api/v1/poster` |
| Ownership | Every row `org_id` = **pr** `0198c2d1-0000-7000-8000-000000000004` |
| Identity | Response `id` = **lineage_id**; head = max `version` |
| Propose | Optional `venue_id` / `event_id`; names filled server-side |
| List | Heads only; filters `venue_id`, `event_id`, `status`, `poster_type`, `q` |
| Versions | Contiguous `1…N`; list + get-by-n both work |
| Attachment carry | PATCH / upload **copies** prior files onto the new version (upload then **adds** the new file) |
| Artwork | Presigned `download_url` + `expires_at` (~5 min) on attachments; refresh endpoint |
| Workflow | submit / cancel update head status; **approve/reject are reviews** (see Multi-approver) |
| Multi-approver | Optional reviewers + mandatory PR-admin approval; chip DTO on detail |
| Enrich | Detail: attachments, comments, timeline, **reviewers + review_summary**, staff, latest_status |
| Storage | Multipart upload via **poster** service → RustFS (not `/devutil`) |

---

## Environment

| Item | Value |
| --- | --- |
| Mount | **`/poster`** |
| PR org | `pr` / `0198c2d1-0000-7000-8000-000000000004` |
| Base (emulator) | `http://10.0.2.2:8080/api/v1` |
| Auth | Cookie `convene_session` |
| JSON header | `Content-Type: application/json` on JSON routes (incl. GET) |
| Upload | `multipart/form-data` — **no** JSON Content-Type |
| RustFS (local) | `http://localhost:9000` · bucket `convene-devutil` · keys `rustfsadmin` / `rustfsadmin` |
| Emulator images | If `download_url` host is `localhost`, rewrite to `10.0.2.2` before load |

Dev admin: `admin@gmail.com` / `<seed-password>` (super — bypasses ACL). Staff assignee must be active `org_member` of **pr**.

---

## App flow

1. **Venue / event detail → Propose poster** → `POST /poster` with `venue_id` and/or `event_id` (+ title / `poster_type`).
2. **Same screens → Posters** → `GET /poster?venue_id=` or `?event_id=` (unique lineages / **heads only**).
3. **Tap row → detail** → `GET /poster/{lineage_id}` (head + nested data).
4. **Version history** → `GET /poster/{id}/version` (all versions with attachment snapshots) or `…/version/{n}`.
5. **Artwork** → bind `attachments[].download_url`; on 403/expiry call `GET …/attachment/{attachmentId}`.
6. **Review chips on detail** → render `reviewers[]` as **mini chips** (name + `kind` + `status`). Show “PR admin approval required” while `review_summary.pr_admin_approved == false`.
7. **Add optional reviewers** (PR desk) → picker → `POST /poster/{id}/reviewer` `{ "user_ids": […] }`. Remove pending via `DELETE …/reviewer/{userId}`.
8. **Approve / Reject** → same endpoints for everyone eligible; only `poster.review` flips poster to `APPROVED`/`REJECTED`. Optional users only update their chip.

Existing UI: `PosterListScreen` / `PosterDetailScreen` + `MockPosterService` — swap to HTTP behind `USE_MOCK_API`. Map DTO → `Poster` / `PosterAttachment` / **`PosterReviewer` chips** (`download_url`, `reviewers`, `review_summary`).

---

## Versioning model

- Each version = one `poster` row; **`UNIQUE (lineage_id, version)`**.
- Create: `id = lineage_id`, `version = 1`.
- Bump (new row, same lineage / venue / event):
  - `PATCH /poster/{id}` — metadata; **copies** previous attachments
  - `POST /poster/{id}/attachment` — upload; **copies** previous + adds new file
- Status transitions: **no bump**, head version unchanged.
- Terminal `APPROVED` / `CANCELLED`: no further edit/upload.

```text
DRAFT → IN_REVIEW | CANCELLED
IN_REVIEW → APPROVED | REJECTED | CANCELLED   (APPROVED/REJECTED only via PR-admin review)
REJECTED → IN_REVIEW | CANCELLED
APPROVED / CANCELLED → terminal
```

---

## Multi-approver (chips)

**Rules**

| Actor | How identified | Approve | Reject |
| --- | --- | --- | --- |
| **PR admin** | Has `poster.review` on **pr** (not pre-assigned) | Upserts chip `kind=PR_ADMIN`, status `APPROVED` → poster **`APPROVED`** | Upserts `PR_ADMIN` `REJECTED` → poster **`REJECTED`** |
| **Optional** | Explicitly added via `POST …/reviewer` | Chip `OPTIONAL` `APPROVED` only — poster stays **`IN_REVIEW`** | Chip `OPTIONAL` `REJECTED` only — poster stays **`IN_REVIEW`** |

- **One PR admin approval is mandatory** before the poster is approved (`review_summary.pr_admin_approved`).
- Reviews are **lineage-scoped** (not per version).
- PR admin chips appear when they decide; optional chips appear when added (`PENDING` until they act).

**UI (chips):**

- Row of mini chips on poster detail (and optionally list row if you want a preview).
- Chip label: `name` (fallback short id). Tone by `status`: pending = neutral, approved = positive, rejected = critical.
- Subtle kind mark: e.g. “PR” vs “opt” or different stroke for `PR_ADMIN` vs `OPTIONAL`.
- While `review_summary.pr_admin_approval_required && !pr_admin_approved`, keep a clear “Needs PR admin” hint even if no `PR_ADMIN` chip exists yet (admin appears only after they decide).
- Approve/Reject buttons: enable for users with `poster.review` **or** when current user is an `OPTIONAL` reviewer on this poster (match `user_id`). Optional reject should still collect `reason`.

Timeline may include `REVIEW_RECORDED` when a decision is saved, plus `STATUS_CHANGED` when a PR admin flips the poster.

---

## Version attachment snapshots

**Example after create → upload → patch → second upload:**

| version | attachments |
| --- | --- |
| 1 | (none) |
| 2 | `art-v2.png` |
| 3 | `art-v2.png` (carried) |
| 4 | `art-v2.png` + `art-v4.pdf` |

### Reviewer endpoints

| Method | Path | Perm |
| --- | --- | --- |
| POST | `/poster/{id}/reviewer` | `poster.write` — `{ "user_ids": ["…"] }` add OPTIONAL pending (skips duplicates) |
| DELETE | `/poster/{id}/reviewer/{userId}` | `poster.write` — remove OPTIONAL only if still `PENDING` |
| POST | `/poster/{id}/approve` | PR admin **or** optional assignee |
| POST | `/poster/{id}/reject` | same — body `{ "reason": "…" }` |

### Chip DTO (on detail)

```json
"review_summary": {
  "pr_admin_approval_required": true,
  "pr_admin_approved": false
},
"reviewers": [
  {
    "user_id": "…",
    "name": "Bob",
    "kind": "OPTIONAL",
    "status": "PENDING",
    "reason": null,
    "decided_at": null
  },
  {
    "user_id": "…",
    "name": "Ada",
    "kind": "PR_ADMIN",
    "status": "APPROVED",
    "reason": null,
    "decided_at": "…"
  }
]
```

`kind`: `PR_ADMIN` | `OPTIONAL`  
`status`: `PENDING` | `APPROVED` | `REJECTED`

---

## Authorize (service-layer)

Route ACL still lists `poster.*`; middleware mainly requires a session. Real checks:

| Action | Who |
| --- | --- |
| Create | `poster.write` on **pr**, **or** body has `venue_id`/`event_id` and principal has `venue.read` / `event.read` on that resource’s org |
| List by venue/event | `poster.read` on pr **or** can read that venue/event |
| List all (no filter) | `poster.read` on pr |
| Edit / upload / submit / cancel / comment / add-reviewer | `poster.write` on pr |
| Approve / reject as PR admin | `poster.review` on pr → flips poster status |
| Approve / reject as optional | Must be on `reviewers` list as `OPTIONAL` — chip only |
| Read detail / versions / download URL | `poster.read` on pr **or** venue/event read when linked |

Permissions: `poster.read`, `poster.write`, `poster.review` (see [acl-routing.md](acl-routing.md)).

---

## Endpoints

| Method | Path | Access |
| --- | --- | --- |
| GET | `/poster` | heads — `?venue_id=` `?event_id=` `?status=` `?poster_type=` `?q=` |
| POST | `/poster` | create v1 |
| GET | `/poster/{id}` | head detail (enriched) |
| PATCH | `/poster/{id}` | bump version (metadata) |
| POST | `/poster/{id}/submit` | → `IN_REVIEW` |
| POST | `/poster/{id}/approve` | review decision (PR admin → APPROVED; optional → chip only) |
| POST | `/poster/{id}/reject` | body `{ "reason": "…" }` (PR admin → REJECTED; optional → chip only) |
| POST | `/poster/{id}/cancel` | → `CANCELLED` |
| GET/POST | `/poster/{id}/comment` | list / add on **head** row |
| GET | `/poster/{id}/timeline` | across **entire lineage** |
| GET | `/poster/{id}/version` | all versions **with attachments + download_url** |
| GET | `/poster/{id}/version/{n}` | one version (full detail enrich) |
| POST | `/poster/{id}/attachment` | multipart → RustFS → bump |
| GET | `/poster/{id}/attachment/{attachmentId}` | fresh presigned URL |
| POST | `/poster/{id}/reviewer` | add optional reviewers `{ "user_ids": […] }` |
| DELETE | `/poster/{id}/reviewer/{userId}` | remove pending optional |

### Create body

```json
{
  "title": "Main entrance banner",
  "details": "…",
  "poster_type": "BANNER",
  "venue_id": "<optional>",
  "event_id": "<optional>",
  "assigned_designer": null,
  "due_at": "2026-09-25T18:00:00Z"
}
```

`poster_type`: `BANNER` | `FLEX` | `STANDEE` | `BACKDROP` | `DIGITAL_DISPLAY` | `SOCIAL` | `BADGE` | `SIGNAGE`.

If only `event_id`: server sets `venue_id` from the event. If both: event must belong to that venue.

### Multipart attachment

```text
POST /poster/{lineage_id}/attachment
Content-Type: multipart/form-data

file=<binary>          (required)
name=<optional>
kind=IMAGE|PDF|VECTOR  (default IMAGE)
dimensions=<optional e.g. 1080x1920>
```

### Attachment object (on detail / version list)

```json
{
  "id": "…",
  "name": "art-v2.png",
  "kind": "IMAGE",
  "storage_key": "poster/<lineage>/v2/….png",
  "download_url": "http://localhost:9000/convene-devutil/poster/…?X-Amz-Algorithm=…",
  "expires_at": "2026-09-20T15:45:00Z",
  "size_bytes": 12345,
  "dimensions": "1080x1920",
  "uploaded_by": "…",
  "created_at": "…"
}
```

Refresh when expired:

```http
GET /poster/{lineage_id}/attachment/{attachment_id}
→ { "id", "name", "kind", "download_url", "expires_at" }
```

### Detail DTO (head)

```json
{
  "id": "<lineage_id>",
  "version": 4,
  "org_id": "0198c2d1-0000-7000-8000-000000000004",
  "venue_id": "…",
  "event_id": "…",
  "title": "…",
  "details": "…",
  "poster_type": "BANNER",
  "status": "DRAFT",
  "venue_name": "…",
  "event_name": "…",
  "requested_by_user_id": "…",
  "assigned_designer": "…",
  "rejection_reason": null,
  "due_at": null,
  "attachments": [ /* current head files + download_url */ ],
  "comments": [ { "id", "author_user_id", "author_name", "body", "created_at" } ],
  "timeline": [ { "id", "version", "kind", "message", "detail", "actor_user_id", "occurred_at" } ],
  "review_summary": {
    "pr_admin_approval_required": true,
    "pr_admin_approved": false
  },
  "reviewers": [
    { "user_id": "…", "name": "Bob", "kind": "OPTIONAL", "status": "PENDING", "reason": null, "decided_at": null }
  ],
  "staff_allotments": [ { "id", "org_member_id", "title", "description", "status" } ],
  "latest_status": { "id", "message", "severity", "created_at" },
  "created_at": "…",
  "updated_at": "…"
}
```

Timeline kinds: `CREATED` | `EDITED` | `VERSION_UPLOADED` | `STATUS_CHANGED` | `COMMENT_ADDED` | `REVIEW_RECORDED`.

List response: `{ "posters": [ /* summaries, usually without nested arrays */ ] }`  
Versions response: `{ "versions": [ /* each version with attachments */ ] }`

---

## Cross-domain

| Concern | How |
| --- | --- |
| Staff assign | `POST /staffallotment` — `target_type=poster`, `target_id=<lineage_id>`, `org_id=<pr>` |
| Status notes | `POST /statusupdate` — same target; org = pr |
| Auto venue on staff | If poster has `venue_id`, server may fill allotment `venue_id` |
| Enrich on GET poster | nested `staff_allotments` + `latest_status` + **`reviewers` / `review_summary`** |

Also documented in [staff-allotment-api.md](staff-allotment-api.md) and [status-update-api.md](status-update-api.md) (`target_type=poster`).

---

## UI map

| Screen / action | API |
| --- | --- |
| Venue detail → Propose poster | `POST /poster` `{ venue_id, title, poster_type, … }` |
| Event detail → Propose poster | `POST /poster` `{ event_id, … }` |
| Venue/Event → Posters list | `GET /poster?venue_id=` / `?event_id=` |
| PR desk list | `GET /poster` (+ filters) |
| Poster detail | `GET /poster/{lineage_id}` |
| Show / swipe artwork | `attachments[].download_url` (+ rewrite host) |
| Version history UI | `GET /poster/{id}/version` |
| Upload artwork | `POST /poster/{id}/attachment` multipart |
| Edit copy/title | `PATCH /poster/{id}` |
| Submit / approve / reject / cancel | workflow + review POSTs |
| Reviewer chips | `reviewers` + `review_summary` on detail |
| Add / remove optional reviewers | `POST|DELETE …/reviewer` |
| Assign designer (staff task) | `POST /staffallotment` `target_type=poster` |

---

## Integration checklist

- [ ] Retrofit `PosterApi` + DTOs (`download_url`, `expires_at`, `reviewers`, `review_summary`, nested enrich)
- [ ] `HttpPosterService` behind `USE_MOCK_API` (replace `MockPosterService` binding)
- [ ] Propose CTAs on venue + event detail
- [ ] List deep links `?venue_id=` / `?event_id=`
- [ ] Detail: Coil/Glide on `download_url`; refresh on expiry
- [ ] Version history screen from `GET …/version`
- [ ] Multipart upload (OkHttp `MultipartBody`)
- [ ] Workflow buttons gated by `poster.write` / `poster.review` + status (+ optional-reviewer self)
- [ ] **Mini chips** from `reviewers[]` (kind + status); “Needs PR admin” from `review_summary`
- [ ] Add / remove optional reviewers UI → `POST|DELETE …/reviewer`
- [ ] Staff + status using `target_type=poster` + lineage id
- [ ] Emulator: rewrite RustFS host `localhost` → `10.0.2.2`

---

## Out of scope

AI generation, `event.poster_url`, iOS, hard DELETE, `/devutil` uploads, changing PR org ownership.
