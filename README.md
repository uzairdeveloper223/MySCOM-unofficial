# MySCOM (Unofficial)

[![CI](https://github.com/uzairdeveloper223/MySCOM-unofficial/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/uzairdeveloper223/MySCOM-unofficial/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/uzairdeveloper223/MySCOM-unofficial?include_prereleases&label=release)](https://github.com/uzairdeveloper223/MySCOM-unofficial/releases)
[![Licence: GPL-3.0](https://img.shields.io/badge/licence-GPL--3.0-blue.svg)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin 2.0](https://img.shields.io/badge/Kotlin-2.0-7f52ff?logo=kotlin&logoColor=white)](https://kotlinlang.org)

**[Website and download →](https://uzairdeveloper223.github.io/MySCOM-unofficial/)**

SCOM (SCO) is the telecom operator in Azad Jammu & Kashmir and Gilgit-Baltistan.
To check a prepaid line you dial `*125#`, and the network sends an SMS from
`1234`. The SMS contains the balance and every active bundle in one dense block:

```
Dear Customer Your current balance is  Rs: 49.1, Expiry Date 08-11-2027 18:21:02.
Monthly_Ultra_Onnet_Minutes20000 Expiry Date 02-01-2027 00:00:00.
Monthly_Ultra_Data162309 Expiry Date 02-01-2027 00:00:00.
...
```

This app sends that code, catches the reply, and shows the numbers properly. It
also keeps the SCOM package catalogue on the phone so you can compare bundles
without opening a browser.

**This is not an official SCO app.** SCO did not ask for it, review it, or
support it. The app does not buy packages, send credit, or ask for an account.

## Screens

| Home | Packages |
|---|---|
| ![Home](docs/screenshots/home.png) | ![Packages](docs/screenshots/packages.png) |

| History | Tools | Settings |
|---|---|---|
| ![History](docs/screenshots/history.png) | ![Tools](docs/screenshots/tools.png) | ![Settings](docs/screenshots/settings.png) |

Dark mode follows the system, the app setting, or Android's dynamic colour:

![Home in dark mode](docs/screenshots/home-dark.png)

## What works

- One tap on Home sends `*125#` on the SCOM SIM and catches the answer. The
  reply is read from the USSD callback or from the `1234` SMS, whichever arrives
  first.
- The parser handles the real message: balance, balance expiry, and each bundle
  with its own expiry. Data is stored in MB and shown in GB.
- Bundles are grouped by expiry instead of being added together. The test line
  has two live bundles with different end dates and the screen keeps them apart.
- Snapshots go into Room on the phone. History shows each check, the balance and
  the data used since the previous one.
- If USSD is blocked or the SMS does not arrive, the app offers Retry, Open
  dialer with `*125#` filled in, or Paste. Import SMS reads the latest `1234`
  message on demand.
- Packages shows the public catalogue with live refresh, search, filters, price
  per GB and a detail sheet. Tap any activation code to copy it. It works offline
  from a bundled copy.
- Share the balance card as plain text, export the whole history as JSON from
  Settings, and restore that backup on the same or another phone. Long-press the
  launcher icon for Check balance, Packages and History.
- A home-screen widget shows the latest balance and allowances with a Check
  button, and a Quick Settings tile runs the same check from the shade.
- Two local alerts, off until you turn them on: a low balance notice after a
  check drops below Rs 50, and a 09:00 reminder the day before a bundle expires.
  Both are notifications on the phone only.
- Settings has SIM detection, permissions, the alert switches, a real theme
  switch (system, light, dark), dynamic colour on Android 12+, and an update
  check.

The device test on a OnePlus 8T reads the real carrier SMS from the inbox,
parses it, writes it through Room and reads it back. That test passes.

## Permissions

| Permission | Why |
|---|---|
| `CALL_PHONE` | Send `*125#` when you tap Check balance |
| `READ_PHONE_STATE` | Find the SCOM SIM and send on that subscription |
| `RECEIVE_SMS` | Read the reply from `1234` |
| `READ_SMS` | Only for the Import SMS button |
| `POST_NOTIFICATIONS` | Low balance and expiry alerts |
| `RECEIVE_BOOT_COMPLETED` | Put the daily expiry reminder back after a restart |

The app never needs to be your default dialer or SMS app. It only reads messages
from the allow-listed sender, and it never sends an SMS.

## Build

You need JDK 17 or newer and Android SDK 35.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The APK ends up in `app/build/outputs/apk/debug/`.

Release builds use a signing key kept outside the repository and configured
through GitHub secrets; see [docs/RELEASING.md](docs/RELEASING.md). A release
APK should show `CN=Uzair Mughal, OU=MySCOM` in `apksigner verify` — a
`CN=Android Debug` signer means the secrets were missing and the build is only a
preview.

## Package data

The catalogue comes from [scom.com.pk](https://scom.com.pk/packages/), an
independent guide. It is not SCO's data and it changes without notice. The app
bundles a seed, refreshes at most once a day, filters out roundup articles and
other networks, and tells you to confirm prices on `*111#`. There is no
dependency on SCO's undocumented mobile API.

## Updates

The app reads a `latest.json` from the newest GitHub release and offers the APK
when the `versionCode` is higher. Settings has a manual check. The APK opens in
the browser, so Android's installer stays in charge. There is no silent update
and no in-app purchase. See [updates/README.md](updates/README.md).

## Privacy

Balance messages, snapshots and settings stay in the app's private storage. No
analytics, no account, no server. The only network calls are the daily catalogue
fetch and, later, a speed test you start yourself.

## Credits

Built by [Uzair Mughal](https://uzair.is-a.dev).

## Licence

GPL-3.0. See [LICENSE](LICENSE).
