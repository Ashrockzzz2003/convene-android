# Android API handoffs

Copy-paste kickoffs for Agent chats scoped to `android/convene`. Backend lives on `feat/api-mvp`.

| Order | Handoff | Mount | Status |
| --- | --- | --- | --- |
| 1 | [login-api.md](login-api.md) | `/auth` | Integrated |
| 2 | [acl-routing.md](acl-routing.md) | (UX rules) | Integrated |
| 3 | [venue-api.md](venue-api.md) | `/venue` | Integrated |
| 4 | [staff-allotment-api.md](staff-allotment-api.md) | `/staffallotment` | Integrated |
| 5 | [status-update-api.md](status-update-api.md) | `/statusupdate` | Integrated |
| 6 | [transport-api.md](transport-api.md) | `/transport` | **Rebuild** — independent pickup/drop legs (breaking) |

| 7 | [accommodation-api.md](accommodation-api.md) | `/accommodation` | Integrated |
| 8 | [event-api.md](event-api.md) | `/event` | Integrated |
| 9 | [staff-api.md](staff-api.md) | `/staff` | Integrated (super can create general admin) |
| 10 | [poster-api.md](poster-api.md) | `/poster` | Integrated — uploads via [direct-upload-api.md](direct-upload-api.md) |
| 11 | [procurement-api.md](procurement-api.md) | `/procurement` | Integrated — bills via [direct-upload-api.md](direct-upload-api.md) |
| 12 | [direct-upload-api.md](direct-upload-api.md) | bills + poster attachments | **Integrated** — presign → PUT → confirm |

**Not shipped yet:** standalone `/finance` mount (procurement covers bills).

Always send `Content-Type: application/json` (including GET). Auth is cookie `convene_session` after login.
