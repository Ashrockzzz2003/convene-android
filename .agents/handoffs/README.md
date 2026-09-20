# Android API handoffs

Copy-paste kickoffs for Agent chats scoped to `android/convene`. Backend lives on `feat/api-mvp`.

| Order | Handoff | Mount | Status |
| --- | --- | --- | --- |
| 1 | [login-api.md](login-api.md) | `/auth` | Integrated |
| 2 | [acl-routing.md](acl-routing.md) | (UX rules) | Integrated |
| 3 | [venue-api.md](venue-api.md) | `/venue` | Integrated |
| 4 | [staff-allotment-api.md](staff-allotment-api.md) | `/staffallotment` | Integrated |
| 5 | [status-update-api.md](status-update-api.md) | `/statusupdate` | Integrated |
| 6 | [transport-api.md](transport-api.md) | `/transport` | Integrated |
| 7 | [accommodation-api.md](accommodation-api.md) | `/accommodation` | Integrated |
| 8 | [event-api.md](event-api.md) | `/event` | Integrated |
| 9 | [staff-api.md](staff-api.md) | `/staff` | Ready for Android |

**Not shipped yet:** finance, posters — no handoffs until APIs land.

Always send `Content-Type: application/json` (including GET). Auth is cookie `convene_session` after login.
