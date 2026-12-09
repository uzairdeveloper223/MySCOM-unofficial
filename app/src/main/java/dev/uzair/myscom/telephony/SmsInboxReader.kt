package dev.uzair.myscom.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat

object SmsInboxReader {

    data class Message(
        val sender: String,
        val body: String,
        val receivedAt: Long,
    )

    fun latestBalanceMessage(context: Context): Message? {
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )

        return try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC",
            )?.use { cursor ->
                val senderIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                var checked = 0
                while (cursor.moveToNext() && checked < MAX_SCAN) {
                    checked++
                    val sender = cursor.getString(senderIndex)
                    if (!SmsAllowlist.isAllowed(sender)) continue
                    val body = cursor.getString(bodyIndex) ?: continue
                    if (!body.contains("balance", ignoreCase = true)) continue
                    return@use Message(
                        sender = sender,
                        body = body,
                        receivedAt = cursor.getLong(dateIndex),
                    )
                }
                null
            }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private const val MAX_SCAN = 60
}
