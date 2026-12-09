# Recon, 9 December 2026

These notes come from the test laptop and the SCOM SIM in a OnePlus 8T. I did
not log into an account, call a purchase endpoint, or send credit.

## Network

SCO / SCOM is the Special Communications Organization in AJK and
Gilgit-Baltistan. MCC/MNC is `410-05`.

| Host | Result |
|---|---|
| `sco.com.pk` | DirectAdmin placeholder, not the operator |
| `www.sco.gov.pk` | A `118.107.140.9`, AAAA `2404:8300:a:2::9`. TCP connect times out from this network |
| `apps.sco.gov.pk` | Reachable. `robots.txt` disallows `/api/`, `/dashboard`, `/promotions`. `/health` returns `{"status":"healthy"}` |
| `scom.com.pk` | Independent guide site. Says it is not SCO. Public package JSON |

## Balance message

Dial `*125#` on the SCOM SIM. An SMS arrives from sender `1234`.

I dumped the inbox with:

```bash
adb shell content query --uri content://sms/inbox \
  --projection address:body:date --sort "date DESC" --limit 30
```

The message from the test line:

```
Dear Customer Your current balance is  Rs: 49.1, Expiry Date 08-11-2027 18:21:02.
Monthly_Ultra_Onnet_Minutes20000 Expiry Date 02-01-2027 00:00:00.
Monthly_Ultra_Data162309 Expiry Date 02-01-2027 00:00:00.
Monthly_Ultra_Sms2000 Expiry Date 02-01-2027 00:00:00.
Monthly_Ultra_Offnet_Minutes2000 Expiry Date 02-01-2027 00:00:00.
Monthly_Ultra_Sms1735 Expiry Date 13-12-2026 00:00:00.
Monthly_Ultra_Onnet_Minutes20000 Expiry Date 13-12-2026 00:00:00.
Monthly_Ultra_Offnet_Minutes1971 Expiry Date 13-12-2026 00:00:00.
```

What this tells the parser:

- `Data` is in MB. 162309 MB is about 158.5 GB.
- Two bundles are active with different expiries: 2 Jan 2027 and 13 Dec 2026.
- The unit is part of the name, not a separate field.
- Dates use `dd-MM-yyyy HH:mm:ss`.
- The sender is a short code, not a phone number.

## Package catalogue

`GET https://scom.com.pk/wp-json/gbh/v1/packages`

The response is a JSON array with 77 entries. Fields: `id`, `title`, `url`,
`net`, `price`, `mb`, `min`, `off`, `sms`, `days`, `per`, `kind`, `code`.

40 entries are SCOM. 54 have an activation code. Some entries are roundup
articles rather than a single package, for example "SCOM Monthly Packages: Best
Picks Compared" with 922624 MB. The seed script has to drop those.

The same namespace has `whatsnew`, `subscribe` (POST), `signal` and `admin/*`.
None of those are used.

## Official app and API

`com.sco.app` is "SCO Mobile" 2.0.1, 41.7 MB on APKPure. I did not install or
run it.

`apps.sco.gov.pk/robots.txt` points at `/api/` as the mobile API. There is no
public documentation. The app will not call it, and it will never touch auth,
payment or purchase routes.

## Assets

`docs/assets/scom-wordmark.webp` is a reference wordmark from the guide site. It
is not the app icon. The icon in `design/` is original.

The APKPure icon URL returned 404 text the first time. The copy with `?w=140`
returns a real PNG, but the app does not use it.

## Device

OnePlus 8T `KB2007`, Android 13, ADB serial `fc37fccb`. SCOM SIM active, 4G, SMS
thread from `1234` present.

`adb shell` can read the inbox on this device. Release builds use the normal
`RECEIVE_SMS` permission, not shell access.
