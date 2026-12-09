# MySCOM (Unofficial)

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
also keeps a local copy of the SCOM package catalogue so you can compare bundles
without opening a browser.

**This is not an official SCO app.** SCO did not ask for it, review it, or
support it. The app does not buy packages, send credit, or ask for an account.

## What works right now

This is the M0 preview. Navigation and the visual design are in place, and the
screens run on sample data. The USSD/SMS path, Room storage and real package
sync are M1.

- Home: balance, data, on-net and off-net minutes, SMS, and a separate card for
  each active bundle with its own expiry.
- Packages: catalogue with price per GB, validity and activation code.
- History: local snapshots and a simple usage chart.
- Settings: SIM, code, SMS sender, notifications, theme, update check and the
  disclaimer.

## Updates

The app reads a `latest.json` from the newest GitHub release and offers the APK
when the `versionCode` is higher. Settings has a manual check. The APK opens in
the browser, so Android's installer stays in charge. There is no silent update
and no in-app purchase. See [updates/README.md](updates/README.md).

## Planned

- Send `*125#` on the selected SIM and parse the reply, whether it comes back
  through the USSD callback or as an SMS.
- Keep snapshots in Room and calculate usage between checks.
- Refresh the package catalogue once a day.
- Home screen widgets and a Quick Settings tile.
- Low balance and expiry notifications.
- Speed test, Android data usage, and signal information.
- Urdu.

## Build

You need JDK 17 or newer and Android SDK 35.

```bash
./gradlew :app:assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`.

## Package data

The catalogue comes from [scom.com.pk](https://scom.com.pk/packages/), an
independent guide. It is not SCO's data and it changes without notice. The app
caches it, shows the fetch date, and tells you to confirm prices on `*111#`.
There is no dependency on SCO's undocumented mobile API.

## Privacy

Balance messages, snapshots and settings stay in the app's private storage. No
analytics, no account, no server. The only network calls are the daily catalogue
fetch and, later, a speed test you start yourself.

## Credits

Built by [Uzair Mughal](https://uzair.is-a.dev).

## Licence

GPL-3.0. See [LICENSE](LICENSE).
