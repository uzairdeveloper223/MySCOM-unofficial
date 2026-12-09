# MySCOM plan

Last updated 9 December 2026.

## What it is

An Android app that checks an SCOM prepaid line and shows the result as
something a person can read. SCOM is the SCO network in AJK and Gilgit-Baltistan.
The carrier already gives you the data when you dial `*125#`. The app dials it,
catches the SMS from `1234`, and lays it out.

It also keeps the package catalogue on the phone. It does not sell anything and
does not touch your credit.

## What we know

| Thing | Detail |
|---|---|
| Operator | SCO / SCOM, AJK and Gilgit-Baltistan, MCC/MNC `410-05` |
| Balance code | `*125#` |
| Reply | SMS from sender `1234` |
| Official portal | `apps.sco.gov.pk`, undocumented `/api/` |
| Official app | `com.sco.app`, version 2.0.1 |
| Package data | `scom.com.pk/wp-json/gbh/v1/packages`, 77 rows |
| Test device | OnePlus 8T, Android 13, SCOM SIM |

The real SMS is in [docs/RECON.md](docs/RECON.md). Two details matter:

- The unit is stuck to the name: `Data162309`, `Sms1735`, `...Minutes1971`.
- Two bundles can be active with different expiry dates. Merging them into one
  number would be wrong.

## One check, start to finish

1. The user taps Check balance.
2. The app sends `*125#` on the SCOM subscription with
   `TelephonyManager.sendUssdRequest`.
3. It waits for whichever comes first: the USSD callback text, or an SMS from
   `1234` inside a 60 second window.
4. The parser turns the text into a balance and a list of buckets. Buckets are
   grouped by expiry.
5. The snapshot goes into Room. Home, history and widgets read from there.
6. If nothing arrives in 20 seconds, the user gets Retry, Open dialer, or Paste.

The normal path never opens the dialer. There is more detail in
[docs/FLOW.md](docs/FLOW.md) and [docs/SIM.md](docs/SIM.md).

## Screens

| Screen | Content |
|---|---|
| Onboarding | Unofficial notice, what the app reads, call and SMS permission, SIM picker, demo mode |
| Home | Balance card, four rings (data, on-net, off-net, SMS), one card per active bundle, check button |
| Usage | Per-bundle breakdown, expiry timeline, raw message, import or paste |
| Packages | Filter by type and validity, sort by price or value, code and price per GB |
| Package detail | Full breakdown, activation code, source and fetch date, verify note |
| History | Snapshot list, usage deltas, bar chart, expiry reminders |
| Speed test | Ping, jitter, download, upload, history, warning that it uses data |
| Tools | USSD console, signal and network info, Android data usage, support links |
| Settings | SIM, sender, auto-refresh, notifications, theme, language, backup, disclaimer |
| About | Version, source, licence, credits, privacy, contact |

Empty states get the same attention as the main screens: no SIM, wrong SIM, no
SMS yet, USSD blocked, offline, stale data, and a message the parser could not
read.

## Balance data

`*125#` and the `1234` SMS. No login, no account, no server. The app asks for
`CALL_PHONE` to send the code and optionally `RECEIVE_SMS` to catch the reply.
`READ_SMS` is only for the "Import latest message" button. If the user denies
both SMS permissions, the dialer and paste fallbacks still work.

Dual SIM is handled in [docs/SIM.md](docs/SIM.md): match `41005`, send on that
subscription, remember the choice, and check the subscription on the incoming
SMS before parsing it.

## Package data

The public endpoint on `scom.com.pk` returns an array with `net`, `price`, `mb`,
`min`, `off`, `sms`, `days`, `per`, `kind` and `code`. It is an independent
guide, not SCO. The app will bundle a cleaned copy, refresh at most once a day,
and show the fetch date and a link to the source.

Cleaning rules: drop aggregate articles, convert MB to GB at 1024, keep unknown
values as null instead of zero, and mark entries that cannot be verified.

SCO's own `/api/` is undocumented and belongs to their app. The app will not
depend on it. If SCO later says a read-only package endpoint is fine, an adapter
can go behind a remote flag. Auth and purchase endpoints are out of scope.

## Parser

Profiles live in assets, not code, so another carrier can be added without
touching Kotlin.

```json
{
  "senderAllowlist": ["1234", "SCOM"],
  "balance": "current balance is\\s+Rs:\\s*([\\d.]+)",
  "expiry": "Expiry Date\\s+(\\d{2}-\\d{2}-\\d{4} \\d{2}:\\d{2}:\\d{2})",
  "bucket": "^(\\w+?)(\\d+)\\s+Expiry Date\\s+(.+)$",
  "units": { "Data": "MB", "Onnet_Minutes": "min", "Offnet_Minutes": "min", "Sms": "count" }
}
```

A bucket keeps its raw name, type, remaining value, unit, expiry and confidence.
The UI shows `Monthly_Ultra_Data162309` as "Ultra monthly data, 158.5 GB, expires
2 Jan 2027". Low confidence shows the raw message and asks the user to check it
instead of guessing.

Tests use the real message plus variants: one bundle, no data, extra spaces,
carriage returns, a truncated SMS, and a message from a different sender.

## Design

Green, teal and gold. Large tabular numbers. One ring per allowance. Each bundle
gets its own card so two expiries do not get mixed up. Dark mode uses the same
hues with lower brightness.

The icon is a mountain inside a usage ring, with a small gold dot in the gap.
It is original artwork and stays readable at 48 px. SCO's logo is only kept as a
reference in `docs/assets/` and is not part of the app identity.

Fonts: Sora for display and numbers, Inter for body once they are bundled. The
current build uses the system sans. Urdu will use Noto Nastaliq or the system
fallback.

Motion is short springs, a number roll-up and an arc sweep. Nothing loops, and
reduced-motion settings are respected.

## Privacy and permissions

| Permission | Why |
|---|---|
| `CALL_PHONE` | Send USSD |
| `READ_PHONE_STATE` | List SIMs and pick `41005` |
| `RECEIVE_SMS` | Catch the carrier reply |
| `READ_SMS` | Import the latest `1234` message on demand |
| `POST_NOTIFICATIONS` | Low balance and expiry alerts |
| `ACCESS_NETWORK_STATE` | Speed test and data usage |

No analytics, ads, or crash uploads. The database stays in app storage. Export is
manual. The only network calls are the daily catalogue fetch and a speed test the
user starts.

`READ_SMS` is restricted on Google Play. Distribution will be GitHub Releases and
F-Droid, not Play.

## Legal

The name, README, onboarding and About screen all say this is unofficial and not
affiliated with SCO. The app does not buy, recharge or transfer credit. It does
not collect credentials. Package data is credited to `scom.com.pk`.

The app sends one request per day to the catalogue, not a crawl. If SCO asks us
to stop using an endpoint or a mark, we stop.

## Roadmap

**M0, done.** Repo, Gradle, theme, navigation, icon, demo screens, debug build.

**M1, done.** Telephony, SMS receiver, USSD trigger, parser, Room, history.
Verified on the OnePlus 8T: the device test imports the real `1234` message,
parses it, saves it through Room and reads it back.

**M2, mostly done.** Real dashboard, onboarding, raw-message viewer, empty
states, dark mode and the theme switch in Settings. An accessibility pass and
per-bundle usage detail remain.

**M3, done.** Bundled seed, daily refresh, search, filters, detail sheet,
attribution and copy-code. The catalogue keeps 32 single SCOM offers and drops
roundup articles and other networks.

**M4, mostly done.** Share balance as text, JSON history export and restore,
tap-to-copy package codes, launcher shortcuts, the home-screen widget and the
Quick Settings tile are in. Alerts are real: a low balance notice after a check
and a daily 09:00 expiry reminder, both off until turned on in Settings. Checked
on the OnePlus 8T, including a real low balance notification at Rs 49.1 and a
restore that correctly skipped the existing rows. Urdu remains.

**M5, measure.** Speed test, Android data usage, signal info, package calculator.

**M6, release.** Tests, screenshot tests, baseline profile, signed APK, F-Droid
metadata, screenshots and docs.

## Repo and build

One Android module for now. Packages separate the data, parser and UI, but a
multi-module split can wait until the build actually slows down. Manual
dependency wiring is enough at this size; Hilt can come later if the graph gets
messy.

CI runs `lint`, unit tests and `assembleDebug` on pull requests. A tag builds a
signed release APK, writes checksums and attaches it to the GitHub release.

## Updates

The app checks `latest.json` from the newest GitHub release, falls back to the raw
copy in `updates/`, then to the GitHub releases API. One check a day, and a
manual check in Settings.

The dialog shows the version and notes, and the buttons open the APK or the
release page in the browser. Android handles the install. Nothing is downloaded
or installed silently, and there is no in-app billing anywhere.

The release workflow has `contents: write` so it can create the release and
upload the APK, its `.sha256` file and a fresh `latest.json`. If the signing
secrets are missing it publishes a debug preview with a distinct channel name.
See [updates/README.md](updates/README.md).


## Risks

| Risk | What we do |
|---|---|
| USSD callback is empty on SCOM | Treat the SMS as the main path |
| Carrier changes the SMS format | Profile JSON, confidence score, raw viewer, golden tests |
| SMS permission denied | Dialer and paste fallbacks |
| Two SIMs, wrong one picked | Match `41005`, remember the subscription, verify the reply's SIM |
| OEM battery saver blocks the receiver | Short foreground wait, then a clear retry |
| Package endpoint changes | Bundled seed, cache, stale badge |
| SCO objects | No official API dependency, original icon, visible disclaimer |

## Credits

Built by [Uzair Mughal](https://uzair.is-a.dev).
