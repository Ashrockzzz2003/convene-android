# Handoff: ACL / roles → Android local routing rules

**For:** Android agent / Android owner setting up nav + feature gates  
**Source of truth (backend):** `convene-platform/config/acl/roles.yaml`, `routes.yaml`, `internal/acl/catalog.go` `Authorize`  
**Principal from API:** `POST /auth/login` or `GET /auth/me` → `user`

---

## Mental model (3 layers)

```text
1. Identity flags     → who you are globally
2. Memberships        → which vertical orgs you belong to + role there
3. Permission check   → can you do action X on resource in org Y?
```

Backend never trusts the client for security. Android rules are **UX only** (hide tabs / disable buttons). API still 403s if wrong.

---

## What login/me gives you

```json
{
  "user": {
    "id": "…",
    "email": "…",
    "is_platform_administrator": false,
    "is_general_admin": false,
    "memberships": [
      { "org_id": "…", "org_slug": "transport", "role": "admin" },
      { "org_id": "…", "org_slug": "hall", "role": "member" }
    ]
  }
}
```

| Field | Meaning |
| --- | --- |
| `is_platform_administrator` | **Super admin** — bypass everything |
| `is_general_admin` | **General admin** — all ops permissions in **any** org, including `venue.write` |
| `memberships[]` | Vertical attachments. `role` is only `"admin"` or `"member"` today |
| `org_slug` | Vertical key: `hall`, `transport`, `accommodation`, `finance`, `pr`, `design`, `food`, `sponsor` |
| `org_id` | UUID to pass as `?org_id=` / body `org_id` for that vertical’s resources |

A user can have **multiple memberships** (e.g. transport admin + hall member). Checks are **per org**.

---

## Five identities (product)

| Identity | How you recognize | Access pattern |
| --- | --- | --- |
| Super admin | `is_platform_administrator == true` | Everything, any org |
| General admin | `is_general_admin == true` | Same as vertical **admin** perms **plus** `venue.write`, on **any** org (no membership required for Authorize) |
| Vertical admin | membership `role == "admin"` on org X | Full vertical admin perms **only when resource.org_id == X** |
| Vertical member | membership `role == "member"` on org X | Reduced perms **only on org X** |
| Guest | authenticated, `memberships` empty, both flags false | Self routes only (e.g. `/transport/self`) — no Hub vertical desks |

Priority when evaluating: **super → general → membership match**.

---

## Authorize algorithm (mirror this on Android)

Pseudo-code for “can do `permission` on `resourceOrgId`?”:

```text
fun can(permission: String, resourceOrgId: UUID?): Boolean {
  if (user.is_platform_administrator) return true

  if (user.is_general_admin && GENERAL_ADMIN_PERMS.contains(permission))
    return true   // any org; resourceOrgId may be null or any

  if (resourceOrgId == null) return false

  for (m in user.memberships) {
    if (m.org_id != resourceOrgId) continue
    val rolePerms = when (m.role) {
      "admin"  -> ADMIN_PERMS
      "member" -> MEMBER_PERMS
      else     -> empty
    }
    if (permission in rolePerms) return true
  }
  return false
}
```

**Critical:** `admin` / `member` permission lists on the backend are a **union across all verticals**, but Authorize still requires **org_id match**.  
So a transport `admin` has `procurement.approve` in the role catalog, but **cannot** approve finance resources because finance rows live under the **finance** `org_id`, and they have no membership there.

On Android: do **not** show Finance tab just because role is `admin` somewhere — show Finance only if there is a membership with `org_slug == "finance"` (or `can(perm, financeOrgId)`).

---

## Role → permission sets (copy into Android)

Embed these constants (keep in sync with `config/acl/roles.yaml`).

### `ADMIN_PERMS` (organization role `admin`)

```text
venue.read, venue.notify, venue.status.write, venue.staff.write
event.read, event.write, event.notify, event.status.write, event.staff.write, event.entry.write
staff.read, staff.write
status.read, status.write
notify.send, notify.read
transport.read, transport.request, transport.allot, transport.notify
accommodation.pool.read, accommodation.pool.write, accommodation.room.write, accommodation.allot, accommodation.request
procurement.read, procurement.write, procurement.approve, procurement.comment
bill.read, bill.write
poster.read, poster.write, poster.review
```

**Not included:** `venue.write` (create/update/delete venue catalog).

### `MEMBER_PERMS` (organization role `member`)

```text
venue.read, venue.notify, venue.status.write
event.read, event.notify, event.status.write, event.entry.write
staff.read
status.read, status.write
notify.send, notify.read
transport.read, transport.notify
accommodation.pool.read
procurement.read, procurement.comment
bill.read
poster.read, poster.write
```

**Not included (vs admin):** allot / request (most), room write, procurement write/approve, bill write, staff write, event write, venue.staff.write, poster.review, etc.

### `GENERAL_ADMIN_PERMS`

= `ADMIN_PERMS` **+** `venue.write`

General admin does not need a membership row for Authorize to succeed.

---

## Vertical → which permissions matter for nav

Use **membership `org_slug`** to decide which **section** of the app exists, then **role** to decide depth.

| Hub / app area | Typical `org_slug` | Show section if | Admin-only actions (examples) |
| --- | --- | --- | --- |
| Halls / events | `hall` | membership on hall **or** general/super | event.write, event.staff.write |
| Transport desk | `transport` | membership on transport **or** general/super | transport.allot, transport.request (desk) |
| Accommodation desk | `accommodation` | membership on accommodation **or** general/super | room.write, allot |
| Finance | `finance` | membership on finance **or** general/super | procurement.approve, bill.write |
| PR / posters | `pr` | membership on pr **or** general/super | poster.review |
| Food / design / sponsor | `food` / `design` / `sponsor` | membership (venues typed by org) | same venue.read pattern; CUD venue still general/super only |
| Venue catalog CUD | any | `can("venue.write", orgId)` → only general/super | POST/PATCH/DELETE `/venue` |
| Guest self | — | logged in, no desk memberships | `/transport/self`, `/accommodation/me`, etc. |

### Suggested Android helpers

```text
fun isSuper() = user.is_platform_administrator
fun isGeneral() = user.is_general_admin
fun membershipsFor(slug: String) = user.memberships.filter { it.org_slug == slug }
fun hasVertical(slug: String) = isSuper() || isGeneral() || membershipsFor(slug).isNotEmpty()
fun canOnOrg(permission: String, orgId: UUID) = /* Authorize mirror */
fun canVenueWrite() = isSuper() || isGeneral()  // venue.write
```

**Routing examples**

- Show **Transport** tab iff `hasVertical("transport")`.
- Show **Allot cab** iff `canOnOrg("transport.allot", transportOrgId)` (admin membership or general/super).
- Show **Create venue** iff `canVenueWrite()`.
- Guest home: no Hub desks; only self-serve entry points.

---

## Admin vs member cheat sheet (high signal)

| Capability | admin (on that org) | member (on that org) | general/super |
| --- | --- | --- | --- |
| Read venues of that type | yes | yes | yes (any) |
| Create/edit/delete venue | no | no | yes |
| Transport list / notify | yes | read + notify | yes |
| Transport allot / desk new | yes | no | yes |
| Accommodation allot / rooms | yes | pool read only | yes |
| Procurement approve | yes | no (comment/read) | yes |
| Staff allotment write | yes | read only | yes |
| Status update write | yes | yes | yes |

---

## Route classes (backend; Android approx)

| Class | Meaning | Android |
| --- | --- | --- |
| `public` | no session | login, register |
| `authenticated` | any session | `/auth/me` |
| `self` | session + “owns this resource” | guest cab request, my stay |
| `permission` + `scope: org` | session + `Authorize(perm, org_id)` | almost all Hub APIs |

Android should gate screens with the same permission strings the API uses (`transport.allot`, `venue.write`, …).

---

## Multi-org UX tip

If user has several memberships:

1. Build Hub sections from **distinct `org_slug`s** in memberships (+ all sections if general/super).
2. When calling APIs, pass that section’s **`org_id`** (from the membership), not a guessed slug-only filter.
3. Role can differ per org — compute `canOnOrg` with **that** membership’s role.

---

## Mount path quirks (Android)

Routegen mounts use the Go package name (no hyphens):

| Feature | HTTP mount | Permission |
| --- | --- | --- |
| Venue | `/venue` | `venue.*` |
| Staff allotment | `/staffallotment` | `staff.read` / `staff.write` |
| Status update | `/statusupdate` | `status.read` / `status.write` |
| Transport | `/transport` | `transport.*` |

Do not call `/staff-allotments` or `/status-updates` — those ACL aliases are not the live mounts.

Handoffs: [staff-allotment-api.md](staff-allotment-api.md), [status-update-api.md](status-update-api.md), [transport-api.md](transport-api.md).

---

## Keep in sync

When backend changes `config/acl/roles.yaml`, update Android `ADMIN_PERMS` / `MEMBER_PERMS` / `GENERAL_ADMIN_PERMS` (or ship a tiny `/acl/catalog` later). Until then, duplicate the lists from this file.

Backend files:

- `config/acl/roles.yaml`
- `config/acl/routes.yaml`
- `internal/acl/catalog.go` → `Authorize`

