package dev.uzair.myscom.telephony

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

data class SimLine(
    val subscriptionId: Int,
    val slot: Int,
    val carrier: String,
    val isScom: Boolean,
) {
    val label: String
        get() = buildString {
            append(carrier.ifBlank { "SIM" })
            if (slot >= 0) append(" · SIM ").append(slot + 1)
        }
}

class SimManager(private val context: Context) {

    @SuppressLint("MissingPermission")
    fun lines(): List<SimLine> {
        if (!hasPhonePermission()) return emptyList()
        val manager = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
        val infos = try {
            manager.activeSubscriptionInfoList
        } catch (_: SecurityException) {
            null
        } ?: return emptyList()

        val base = context.getSystemService(TelephonyManager::class.java)
        return infos.map { info ->
            val tm = runCatching { base?.createForSubscriptionId(info.subscriptionId) }.getOrNull()
            val operator = runCatching { tm?.simOperator }.getOrNull().orEmpty()
            val carrier = info.carrierName?.toString().orEmpty()
            SimLine(
                subscriptionId = info.subscriptionId,
                slot = info.simSlotIndex,
                carrier = carrier,
                isScom = operator == SCOM_MCC_MNC ||
                    carrier.contains("SCO", ignoreCase = true),
            )
        }
    }

    /** SCOM if present, otherwise the only active line. */
    fun preferred(): SimLine? {
        val all = lines()
        return all.firstOrNull { it.isScom } ?: all.singleOrNull()
    }

    fun hasPhonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    companion object {
        const val SCOM_MCC_MNC = "41005"
    }
}
