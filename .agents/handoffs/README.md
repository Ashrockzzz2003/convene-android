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
| 9 | [staff-api.md](staff-api.md) | `/staff` | Integrated (super can create general admin) |
| 10 | [poster-api.md](poster-api.md) | `/poster` | Integrated — versions, artwork URLs, multi-approver chips, Coil + open-external |
| 11 | [procurement-api.md](procurement-api.md) | `/procurement` | Integrated — HTTP + chips + bill multipart + FileProvider open |

**Not shipped yet:** standalone `/finance` mount (procurement covers bills).

Always send `Content-Type: application/json` (including GET). Auth is cookie `convene_session` after login.
