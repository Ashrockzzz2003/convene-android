# Play Console — default store listing (en-US)

Copy these into **Store presence → Default store listing**.

## App name (≤30)

```
Convene
```

## Short description (≤80)

```
Event ops in one place — transport, stay, venues & desk tools for Amrita.
```

(46–72 chars depending on punctuation; stays under 80.)

Alternate:

```
Book campus cabs, track your ride, and run conference ops in one app.
```

## Full description (≤4000)

```
Convene is the operations app for Amrita conference & campus events — built for guests and the desk teams who run transport, stay, venues, and more.

FOR GUESTS
• Book a pickup to campus or a drop when you leave
• See your ride status in real time — from request to assigned driver
• Call your driver in one tap once a cab is allotted
• Ask the desk to reschedule or cancel if plans change
• Add a return drop anytime while your trip is open

FOR THE TRANSPORT DESK
• Queue of upcoming pickups and drops, sorted by time
• Assign college or private cabs with driver and vehicle details
• Complete trips with distance, reopen or cancel when needed
• See guest change requests (move / cancel) and act in one place
• Create requests for guests and jump straight to assign

ALSO IN CONVENE
• Venues & events — browse, detail, and day-of status
• Stay — pools, rooms, and guest allotments
• Finance — Spend and Bills for ops teams
• Design — artwork review for posters and print
• Work — assignments for desk members
• People directory and role-aware access so each vertical sees what they need

Sign in with your Convene account. Guests land on their trips; desk members get the full ops hub.

Developed for ACM Amrita conference operations.
```

## Graphics checklist

| Asset | Spec | File |
| --- | --- | --- |
| App icon | 512×512 PNG | `store/play/ic_launcher_512.png` |
| Feature graphic | 1024×500 PNG | `store/play/feature_graphic.png` |
| Phone screenshots | 2–8, 9:16 (~1080×2424) | `store/play/screenshots/` |

### Screenshots ready to upload

1. `01_launch.png` — Welcome  
2. `02_guest_home.png` — Guest trip + driver  
3. `03_hub.png` — Ops hub  
4. `04_transport_queue.png` — Desk cab queue  
5. `05_transport_detail.png` — Request detail / assign  
6. `06_stay.png` — Stay / accommodation  

Upload at least **4** for Play promotion eligibility (all are ≥1080 on each side).

## Categories / contact (Store settings — fill in Console)

- App category: **Business** or **Productivity**
- Contact email: your ACM / maintainer address
- Privacy policy URL: required if you collect account data (login) — host one before production publish

## Release 1.0.4 (versionCode 5)

Signed AAB (local, gitignored):

```
app/build/outputs/bundle/hostedRelease/app-hosted-release.aab
```

Also copied to `store/play/convene-1.0.4-hosted-release.aab` so a Gradle clean does not wipe it.

Hits Cloud Run **PROD**: `https://convene-api-prod-296465730011.us-central1.run.app/api/v1/`

R8 mapping for Play deobfuscation:

```
app/build/outputs/mapping/hostedRelease/mapping.txt
```

### What’s new (Play release notes, ≤500)

```
Registrations desk with conference-role filters and earnings. Start, finish, reopen, or cancel work. People profiles and place rosters. Finance summary and dispatch. Hub and Stay polish. Store builds now use the production API.
```

### Console upload

1. [Play Console](https://play.google.com/console) → Convene (`com.ashapps.convene`)
2. **Test and release → Production** (or Internal testing first)
3. **Create new release** → upload `convene-1.0.4-hosted-release.aab`
4. Paste What’s new above
5. Optional: **App bundle explorer → Downloads** → upload `mapping.txt` if Play does not pick it from the AAB
6. Review store listing copy above (Design / Spend / Work / Registrations)
7. Confirm privacy policy URL is set under **App content → Privacy policy**
8. **Start rollout to Production**

Screenshots in `store/play/screenshots/` still work for an update. Recapture Hub (`03`) and add a Registrations shot when you next sit with the emulator.
