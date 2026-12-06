# Convene

Event ops in one place — transport, stay, venues, and desk tools.

Android client for ACM Amrita conference operations. Guests book campus cabs and track their ride. Desk teams run Hub, Transport, Stay, Finance, Design, Work, and Registrations from one signed-in app.

<p align="center">
  <img src="store/play/screenshots/01_launch.png" width="30%" alt="Welcome" />
  <img src="store/play/screenshots/02_guest_home.png" width="30%" alt="Guest transport" />
  <img src="store/play/screenshots/03_hub.png" width="30%" alt="Ops hub" />
</p>
<p align="center">
  <img src="store/play/screenshots/04_transport_queue.png" width="30%" alt="Transport queue" />
  <img src="store/play/screenshots/05_transport_detail.png" width="30%" alt="Transport request" />
  <img src="store/play/screenshots/06_stay.png" width="30%" alt="Stay" />
</p>

## Related

- **API** — [Ashrockzzz2003/convene-api](https://github.com/Ashrockzzz2003/convene-api)
- **Web** — [Ashrockzzz2003/convene-studio](https://github.com/Ashrockzzz2003/convene-studio)
- **Android** — [Ashrockzzz2003/convene-android](https://github.com/Ashrockzzz2003/convene-android)
- **iOS** — [Ashrockzzz2003/convene-ios](https://github.com/Ashrockzzz2003/convene-ios)

## Stack

Kotlin / Jetpack Compose / Material 3, Navigation 3, Hilt, Retrofit cookie session (`convene_session`) against the API.

| Variant | API |
| --- | --- |
| **`hostedDebug`** | DEV Cloud Run |
| **`hostedRelease`** (Play) | PROD Cloud Run |
| `localDebug` | `http://10.0.2.2:8080/api/v1/` |

```bash
./gradlew :app:installHostedDebug
adb shell am start -n com.ashapps.convene/.MainActivity
```
