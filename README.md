# Convene (Android)

Android client for **Convene** — conference operations (venues, events, transport, stay, finance, and PR). Built with Jetpack Compose. Twin of the [iOS Convene](https://github.com/IAmRiteshKoushik/convene) app.

## Related Projects

- **Backend** — [convene-platform](https://github.com/IAmRiteshKoushik/convene-platform)
- **iOS** — sibling repo at `ios/convene`
- **Web** — [convene-studio](https://github.com/IAmRiteshKoushik/convene-studio)

## Stack

- Kotlin 2.4 / AGP 9.4 / Compose BOM 2026.08 / Material 3
- Navigation 3 (`NavDisplay` + per-tab back stacks)
- Hilt + KSP
- In-memory mocks (no real API yet)

## What's Implemented

- Convene Material 3 theme and Hilt-backed session/authentication
- Navigation 3 with retained back stacks for **Hub** · **Transport** · **Stay** · **Finance** · **PR**
- Hub venue/event carousels, search, detail navigation, event check-in entries, and Staff directory
- Cab administration, accommodation pools/rooms, procurements/bills, and poster review surfaces
- Shared status, notification, staff-assignment, and review components
- Deterministic in-memory mocks with UUIDs shared with the iOS app

### Not yet wired
- Real `convene-platform` API, RBAC, push, offline sync

## Mock credentials

- Any valid email and non-empty password signs in
- `firsttime@example.com` → OTP challenge; code `123456`

## Build / test / run (Pixel_9)

```bash
export ANDROID_SERIAL=emulator-5554
cd android/convene
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:installDebug
adb shell am start -n com.ashapps.convene/.MainActivity
adb shell pidof com.ashapps.convene
./gradlew :app:connectedDebugAndroidTest
```

## Performance

Mock latency defaults to **0ms** (`DebugMockLatency.enabled = false`). Tab stacks are retained; lists use Lazy* with stable keys.

Release builds enable R8 full mode (`optimization { enable = true }`). Run `./gradlew :app:analyzeReleaseR8Config` to inspect keep-rule impact.
