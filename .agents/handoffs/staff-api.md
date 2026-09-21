# Handoff: Staff (Admin Users) API → Android

**For:** Android agent in `android/convene`  
**Backend:** `convene-platform` on `feat/api-mvp`  
**Depends on:** [login-api.md](login-api.md), [acl-routing.md](acl-routing.md)  
**Related:** [staff-allotment-api.md](staff-allotment-api.md) (tasks on entities; assignees come from this directory)  
**Goal:** Replace `MockStaffService` directory with HTTP against `/api/v1/staff`. Staff = unique **users**; verticals = org memberships.

---

## Kickoff

> Read `.agents/handoffs/staff-api.md`. Integrate the admin users directory against `/api/v1/staff`. Map DTOs → `StaffMember` (`verticals` ← `orgs[].org_slug`; `category` default `OTHER`). List scoped by vertical; create with `name`+`email` (+ optional `phone`, `org_ids`). Gate with `staff.read` / `staff.write`. Keep `USE_MOCK_API`. Use this list for allotment assignee pickers (`GET /staff?org_id=`).

---

## Environment

| Item | Value |
| --- | --- |
| Mount | **`/staff`** |
| Base | `http://10.0.2.2:8080/api/v1` |
| Auth | Cookie `convene_session` |
| Header | `Content-Type: application/json` always |

---

## Access

| Caller | List / get | Create / patch / delete |
| --- | --- | --- |
| Vertical admin (or member with `staff.read`) | Users who are active members of **their** readable orgs | Write needs `staff.write` (admin+) on those orgs |
| General / super | **All** users | Suspend on DELETE; any `org_ids` |

---

## Endpoints

| Method | Path | Perm |
| --- | --- | --- |
| GET | `/staff` | `staff.read` — `?org_id=` `?q=` |
| POST | `/staff` | `staff.write` |
| GET | `/staff/{id}` | `staff.read` |
| PATCH | `/staff/{id}` | `staff.write` |
| DELETE | `/staff/{id}` | `staff.write` |

### Create

```json
{
  "name": "Meera S.",
  "email": "meera@example.com",
  "phone": "+91…",
  "org_ids": ["0198c2d1-0000-7000-8000-000000000001"],
  "org_role": "member",
  "is_general_admin": false
}
```

Uses shared **EnsureVerifiedUser** (same as cab desk / bed allot / speakers): creates verified account + random password if email unknown. Returns `provisional_password` only when newly provisioned. Attaches **`org_role`** (`admin`|`member`, default `member`) on each `org_id`. Assigning `admin` requires platform or general admin. Vertical admin omitting `org_ids` attaches to all orgs they can write.

**Mixed org+role combos:** one create applies a single `org_role` to all listed `org_ids`. Android groups memberships by role and issues one create per role (same email) so a person can be Hall **admin** and Transport **member**.

**`is_general_admin: true`** — **platform super admin only**. Grants PLATFORM `general_admin` role; `org_ids` optional.

### List envelope

```json
{ "users": [ { "id", "name", "email", "phone", "state", "orgs": [{ "org_id", "org_slug", "role" }], "created_at", "updated_at" } ] }
```

### Patch

```json
{ "name": "…", "phone": "…", "add_org_ids": ["…"], "remove_org_ids": ["…"] }
```

Email is **immutable** after create (Android locks the field on edit).

Create responses may include `provisional_password` when EnsureVerifiedUser provisions a new account — surface once in UI (same pattern as cab / bed allot).

### Delete

- Vertical admin: detach from **their** orgs only (soft membership remove).
- General/super: suspend the user account.

---

## Android mapping

| `StaffMember` | API |
| --- | --- |
| `id` | `id` |
| `name` / `email` / `phone` | same |
| `category` | default `OTHER` (not stored yet) |
| `verticals` / `memberships` | `orgs[].org_slug` + `orgs[].role` → `StaffOrgMembership` |

Assignee picker: `GET /staff?org_id={allotmentOrgId}` instead of fake self-only list.

---

## Smoke curls

```bash
HDR=(-H 'Content-Type: application/json')
BASE=http://localhost:8080/api/v1
HALL=0198c2d1-0000-7000-8000-000000000001

curl -sS -b /tmp/cj "${HDR[@]}" -d "{\"name\":\"Desk Guest\",\"email\":\"guest-new@example.com\",\"org_ids\":[\"$HALL\"]}" \
  "$BASE/staff"
curl -sS -b /tmp/cj "${HDR[@]}" "$BASE/staff?org_id=$HALL"
```

---

## Backend source of truth

- `internal/service/userprovision/ensure.go` — shared register-if-missing
- `internal/service/staff/`, `internal/controller/staff/`
- `internal/models/staff/models.go`
- `config/acl/routes.yaml` (`/staff`)

---

## Out of scope

- Category column
- Promoting users to vertical **admin** via this API
- Nested `/venue/:id/staff`
- iOS
