# Balance-check flow

Tap once. The app sends `*125#` on the SCOM SIM, catches the reply, parses it,
and saves a snapshot. The dialer does not open.

## First run

The onboarding screen explains that the app is unofficial and asks for two
permissions:

- `CALL_PHONE`, to send USSD.
- `RECEIVE_SMS`, to read SCOM's reply.

`READ_SMS` is optional and only used by "Import latest message". If the user
denies SMS access, the dialer and paste fallbacks still work.

The app lists the active SIMs. It picks the one with MCC/MNC `41005` and
remembers it. If there is no match, or two lines match, it shows a picker.

## Normal check

1. The user taps Check balance on Home, a widget, or the Quick Settings tile.
2. The app gets the saved subscription and calls
   `TelephonyManager.sendUssdRequest("*125#", callback, handler)`.
3. The UI shows a pending state with a 20 second countdown and a Cancel button.
4. The first of these wins:
   - USSD callback text. Parse it.
   - An SMS from `1234` whose subscription matches the one we dialled. Parse it.
5. The parser groups the buckets by expiry, saves a snapshot in Room, and the UI
   updates.
6. The raw message is kept. "View raw" opens it.

## When nothing arrives

| Situation | What happens |
|---|---|
| No callback and no SMS after 20 s | Retry, Open dialer, or Paste |
| SMS permission denied | Open dialer with `*125#` filled in, or Paste |
| USSD blocked on the chosen SIM | Retry, Open dialer and pick the SIM there, or Paste |
| Reply comes from another SIM | Show a warning and do not mix it into the account |
| Parser confidence is low | Show the numbers as unverified and open the raw message |

## What the app never does

- It does not need to be the default dialer or the default SMS app.
- It does not send SMS.
- It only reads messages from the allow-listed sender, and only inside the
  correlation window for a check it started.
- It does not buy, recharge or transfer credit.
- It does not dial arbitrary codes quietly. `*125#` is allow-listed. Other codes
  in the USSD console need a confirmation.

## Auto-refresh

Off by default. The setting is "check on app open if the last snapshot is older
than 30 minutes". The user can turn it off.
