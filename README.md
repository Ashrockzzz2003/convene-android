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
- Retrofit / OkHttp cookie session against `convene-platform`

## Backend flavors

| Variant | API base |
| --- | --- |
| **`hostedDebug`** (default debug) | DEV `https://convene-api-u4i6xemyda-uc.a.run.app/api/v1/` |
| **`hostedRelease`** (Play / default release) | PROD `https://convene-api-prod-296465730011.us-central1.run.app/api/v1/` |
| `localDebug` | `http://10.0.2.2:8080/api/v1/` (emulator → host) |

Seed login details stay out of this repo; ask a maintainer for the hosted demo password.

## Play Store assets

High-res launcher artwork for listing upload:

- `store/play/ic_launcher_512.png` — 512×512 (Play Console app icon)
- `store/play/ic_launcher_512_round.png` — circular preview

The app uses adaptive icons (`mipmap-anydpi` + `drawable/ic_launcher_*`) matching the in-app dotted logo on Google Blue `#1A73E8`.

## Build / test / run (Pixel_9)

```bash
export ANDROID_SERIAL=emulator-5554
cd android/convene
./gradlew :app:assembleHostedDebug :app:testHostedDebugUnitTest
./gradlew :app:installHostedDebug
adb shell am start -n com.ashapps.convene/.MainActivity
# Local API instead:
# ./gradlew :app:installLocalDebug
```

## Performance

Mock latency defaults to **0ms** (`DebugMockLatency.enabled = false`). Tab stacks are retained; lists use Lazy* with stable keys.

Release builds enable R8 full mode (`optimization { enable = true }`). Run `./gradlew :app:analyzeReleaseR8Config` to inspect keep-rule impact.
