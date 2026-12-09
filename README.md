# ROPhone

ROPhone is a native Android dialer project with a concrete-gray, One UI-inspired interface. The first alpha is built around Android's public Telecom APIs rather than a simulated calling screen.

## Current implementation

- Default dialer role request and `ACTION_DIAL` handling.
- `InCallService` integration for incoming and ongoing cellular calls.
- Real outgoing calls through `TelecomManager.placeCall()`.
- SIM account selection with an optional remembered choice.
- Contacts Provider: browse, search, add, edit, favorite, and delete contacts.
- Call log: incoming/outgoing/missed filters, search, duration, date/time, callback, and delete action.
- Local blocked-number list. The default dialer rejects matching incoming calls through `InCallService`; the optional `CallScreeningService` can screen calls earlier when Android grants that role.
- Light, dark, and follow-system themes.
- Full-screen call UI with answer/reject, hang up, mute, speaker, and hold controls.
- Generated icon artwork with no lettering.

## Platform

- Kotlin + Jetpack Compose + Material 3.
- `minSdk = 29` (Android 10); compiled against Android 16 SDK (API 36); target SDK 36.
- Uses public Android Telecom, Contacts Provider, and Call Log APIs.
- No analytics SDK, ads SDK, cloud backend, paid service, or external account is required by the app.

## Build

GitHub Actions runs unit tests and builds both debug and optimized release APKs on pushes to `main`, pull requests, and manual workflow dispatches. Open the **Actions** tab, choose **Android build**, and download the `rophone-apk` artifact from a successful run.

For a local Android build, open the repository in a recent Android Studio version that supports AGP 9.4 and Android 17 SDK, then run `:app:assembleDebug`.

## First launch

1. Install the debug APK.
2. Open ROPhone and choose **Назначить по умолчанию** to request the Android default-dialer role.
3. Grant Contacts, Call Log, and Phone State permissions when prompted.
4. Open Settings and optionally grant the call-screening role. The default-dialer service also checks the local block list when incoming calls are delivered to it.
5. Test with a non-emergency number and a second device. Emergency calls always remain under the system/preloaded dialer.

## Testing status

A successful cloud build verifies compilation and unit tests. It does **not** prove that every carrier/Samsung-specific call flow works. Real incoming/outgoing calls, dual-SIM routing, Bluetooth audio routing, call waiting, role prompts, and call-log permissions still require device testing on the Galaxy A36 5G.

The animated waveform is visual feedback only. Android does not expose a normal third-party dialer with unrestricted access to the cellular call's audio stream, so ROPhone does not record or analyze call audio.
