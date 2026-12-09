package dev.uzair.myscom.telephony

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.first().displayOriginatingAddress ?: return
        if (!SmsAllowlist.isAllowed(sender)) return

        val body = messages.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
        if (body.isBlank()) return

        val subscriptionId = intent.getIntExtra(
            EXTRA_SUBSCRIPTION,
            intent.getIntExtra(EXTRA_SUBSCRIPTION_INDEX, -1),
        )
        val receivedAt = messages.maxOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            try {
                BalanceChecker.onSms(
                    context = context.applicationContext,
                    subscriptionId = subscriptionId,
                    sender = sender,
                    body = body,
                    receivedAt = receivedAt,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val EXTRA_SUBSCRIPTION = "subscription"
        const val EXTRA_SUBSCRIPTION_INDEX = "subscription_index"
    }
}
