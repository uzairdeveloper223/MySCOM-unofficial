# Dual SIM

SCOM is MCC/MNC `410-05`. The app targets that subscription directly and does
not rely on the default SIM.

## Pick the line

```kotlin
val manager = context.getSystemService(SubscriptionManager::class.java)
val base = context.getSystemService(TelephonyManager::class.java)

val scomSims = manager.activeSubscriptionInfoList.filter { info ->
    val tm = base.createForSubscriptionId(info.subscriptionId)
    tm.simOperator == "41005" ||
        info.carrierName?.contains("SCO", ignoreCase = true) == true
}
```

- One match: use it without a prompt.
- No match or more than one: show carrier, slot and a masked number, then let the
  user choose.
- Save the `subscriptionId` plus carrier and slot. If either changes, ask again.
- `OnSubscriptionsChangedListener` keeps the list current.

`READ_PHONE_STATE` is required to read subscriptions. The app asks when the user
first checks a balance, not at launch.

## Send the code

```kotlin
val tm = base.createForSubscriptionId(subId)
tm.sendUssdRequest("*125#", callback, handler)
```

Catch `SecurityException` and send the user back to the permission screen. Do not
crash.

## Match the reply

Incoming SMS broadcasts carry the subscription index. Accept a message only when
all three are true:

1. The subscription matches the SIM we dialled.
2. The sender is `1234` or another allow-listed short code.
3. It arrived inside the check's time window.

The USSD callback is already tied to the `TelephonyManager` instance, so it is
per-SIM.

If a message arrives from the other SIM, show "Reply came from a different SIM"
instead of adding it to the wrong account.

## Fallback

Some OEMs block USSD on a non-default subscription. If that happens:

1. Retry on the same SIM.
2. Open the dialer with `*125#` filled in. The user picks the SIM there.
3. Paste the message.

## Widgets and Quick Settings

Use the saved subscription. If it is missing or ambiguous, open the app's SIM
picker. Do not guess.
