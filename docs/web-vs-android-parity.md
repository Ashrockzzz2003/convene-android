# Web vs Android feature parity

Source of truth: convene-studio at `/Users/ashrock_m13/Ashrockzzz/web/convene-studio`. Android destinations: [`app/src/main/java/com/ashapps/convene/navigation/NavKeys.kt`](../app/src/main/java/com/ashapps/convene/navigation/NavKeys.kt).

**Out of scope:** `/agent` and `/agent/$conversationId`. Not compared, not listed as missing.

**Remaining after the 2026-10-25 parity build:** Agent (out of scope) and **blocked live Notify** (no `/notify` or `/notifications` mount on the hosted API; web has no notify HTTP client either). Android [`NotifyScreen.kt`](../app/src/main/java/com/ashapps/convene/ui/notify/NotifyScreen.kt) stays on `MockNotifyService`.

```mermaid
flowchart LR
  subgraph remaining [Remaining]
    Agent["/agent out of scope"]
    Notify["Live Notify blocked"]
  end
  subgraph built [Parity built]
    Hub["Hub venues events"]
    People["People Work Person Place"]
    Finance["Finance dispatch"]
    Users["Registrations"]
    Stay["Stay pool room"]
    Theme["Theme Status"]
  end
```

---

## Remaining

1. **AI Agent** — out of scope.
2. **Live Notify** — **blocked**. Probed hosted `https://convene-api-u4i6xemyda-uc.a.run.app/api/v1/notify` and `/notifications` → 404. Web has no `/notify` client (Soon tile only). Do not invent endpoints. Android Ops still opens the mock compose sheet.

---

## Built (was missing)

### Hub / venues / events

- Kind chips All / Hall / Food / PR / Design / Sponsor.
- Show hidden venues (`include_hidden`) for venue writers.
- `Venue.isHidden` on the form; Hide / Show on the venue page (DELETE hide, PATCH `is_hidden=false`) with snackbar undo.
- Events grouped Happening now / Upcoming / Past.
- Sidebar meta: owner desk, visibility, copy venue ID.
- Venue Ops → place-filtered Finance.
- Event **Expected** roster (registered, no entry).
- DELETE labels: **Undo check-in** vs **Remove walk-in**.
- Register dialog keep-open “add another”.

### Stay

- `PATCH/DELETE /accommodation/pool/{id}` — edit and delete pool.
- Room allotments split Live vs Past (`RoomAllotment.isActive`).

### Status / theme / labels

- Edit own or moderate status updates (`staff.write` / general / super); manual source only.
- DataStore `convene.theme` = light / dark / system on Account + Welcome.
- Super/general **Approve globally** label on spend, bills, posters (same `POST …/approve`).

### People + Work

- Work statuses accept and send `upcoming` / `active` / `done` / `cancelled` (`active`→ongoing, `done`→completed).
- `WorkItem` destination: Start → `active`, Mark done → `done`, Reopen → `upcoming`, Cancel → `cancelled`, edit details, status jump. Assignee or `staff.write` may change status.
- My Work: searchable cards open `WorkItem`; People shortcut for org admins.
- `StaffPerson`: Profile (memberships, edit, demo-password copy/mailto) and Work.
- Directory rows open the person page; `role:` / `type:` / `org:` query tokens.
- `PlacePeople` from venue/event Ops People: On assignment / Available on desk / Unlinked; Assign FAB.

### Finance

- `GET /procurement/summary` tiles: Income / Available / To dispatch / Dispatched.
- `POST /procurement/{id}/dispatch` and `/undispatch` `{ amount_cents }` on approved spend.
- Gate: `canDispatchProcurement` (super/general or finance `procurement.approve`).
- Venue-scoped Finance list (`FinanceHome(venueId)`), client-filtered on `venue_id`.

### Registrations

- `UsersApi`: `GET /users/registrations`, `POST /users/sync`, `GET /users/revenue`.
- Hub chrome for `needsUsers` (`canStaffWriteAnywhere`).
- Search, status/stay filters, list, Earnings (GST toggle + share CSV), Sync confirm, stay-room link when `needsStay`.

---

## Per-route (current)

Legend: **Yes** = exists. **Partial** = smaller UX difference, not a product gap. **Blocked** = no live API.

### Auth and account

- Welcome / sign-in / forgot / OTP — **Yes**. Theme picker on welcome — **Yes**.
- Account: name, email, version, Work jump, theme, sign out — **Yes**.

### Guest home — `/home`

- Book transport, stay request, change/cancel — **Yes**. Stay desk does not show My Stay (intentional).

### Hub / venue / event

- Search, chips, hidden, create/edit, hide/show, event groups, People, Finance, Design, Status — **Yes**.
- Notify from Ops — **Blocked** (mock sheet).

### Transport / Stay / Design / Status

- Live HTTP desks — **Yes**.
- Pool edit/delete, past allotments, status edit — **Yes**.

### Finance

- Spend / Bills, summary tiles, dispatch/undispatch, venue filter, Approve globally label — **Yes**.

### People / Work / Registrations

- Directory tokens, person page, place roster, work item lifecycle, My Work search, Registrations desk — **Yes**.

### Notify

- Web: Soon tile, no client.
- Android: mock-only. Hosted `/notify` and `/notifications` 404. **Blocked.**

---

## Present on Android (do not treat as missing)

- Welcome, sign-in, forgot password, OTP, password visibility, theme.
- Guest book cab + stay + change/cancel + driver call.
- Hub venue grid + create/edit/hide + schedule event + kind/hidden filters.
- Transport queue + detail allot/complete/cancel/reopen.
- Stay rooms-first search/filters, pool edit/delete, add room, assign/move/unassign, live vs past allotments.
- Finance Spend/Bills, summary tiles, dispatch/undispatch, venue-scoped list.
- Design artwork-first list/detail, reviewers, comments, Approve globally label.
- People directory, person page, place roster, query tokens, demo-password copy/mailto.
- Work list + work item Start / Done / Reopen / Cancel.
- Registrations sync, earnings/GST, CSV share, stay links.
- Status timeline post/edit/delete.
- Account version + theme + sign out.
- Event speakers + gate entries (expected / undo check-in / add another).
