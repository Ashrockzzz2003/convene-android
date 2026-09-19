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

### Phase 0
- Convene Material 3 theme (Google Blue accent `#1A73E8`, background `#F8F9FA`)
- Hilt session (`ConveneSession`)
- Auth gate placeholder (Welcome → Hub placeholder)

### Planned (mirror iOS)
Bottom tabs: **Hub** · **Transport** · **Stay** · **Finance** · **PR**

### Not yet wired
- Real `convene-platform` API, RBAC, push, offline sync

## Mock credentials

- Any email/password signs in (Phase 1+)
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
