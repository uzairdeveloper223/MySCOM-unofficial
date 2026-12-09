package dev.uzair.myscom.telephony

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.time.Instant

/**
 * A readable snapshot of the radio. Values that the platform will not give a
 * normal app are null, and the screen says "not reported" rather than guessing.
 */
data class SignalSnapshot(
    val operator: String,
    val networkType: String,
    val bars: Int?,
    val dbm: Int?,
    val dataState: String,
    val roaming: Boolean,
    val simLabel: String?,
    val at: Instant = Instant.now(),
)

object SignalReader {

    private val networkNames = mapOf(
        TelephonyManager.NETWORK_TYPE_GPRS to "GPRS",
        TelephonyManager.NETWORK_TYPE_EDGE to "EDGE",
        TelephonyManager.NETWORK_TYPE_UMTS to "3G",
        TelephonyManager.NETWORK_TYPE_HSDPA to "3G",
        TelephonyManager.NETWORK_TYPE_HSUPA to "3G",
        TelephonyManager.NETWORK_TYPE_HSPA to "3G",
        TelephonyManager.NETWORK_TYPE_HSPAP to "3G+",
        TelephonyManager.NETWORK_TYPE_CDMA to "CDMA",
        TelephonyManager.NETWORK_TYPE_EVDO_0 to "EVDO",
        TelephonyManager.NETWORK_TYPE_EVDO_A to "EVDO",
        TelephonyManager.NETWORK_TYPE_EVDO_B to "EVDO",
        TelephonyManager.NETWORK_TYPE_1xRTT to "1xRTT",
        TelephonyManager.NETWORK_TYPE_LTE to "LTE",
        TelephonyManager.NETWORK_TYPE_NR to "5G",
        TelephonyManager.NETWORK_TYPE_IWLAN to "Wi-Fi calling",
    )

    @SuppressLint("MissingPermission")
    fun read(context: Context): SignalSnapshot? {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        val manager = context.getSystemService(TelephonyManager::class.java) ?: return null
        val line = SimManager(context).preferred()
        val tm = line?.let {
            runCatching { manager.createForSubscriptionId(it.subscriptionId) }.getOrNull()
        } ?: manager

        // signalStrength, level and cellSignalStrengths only exist from Android 10.
        // Keep every one of those calls inside the version check so lint can see
        // they are unreachable below API 29.
        var bars: Int? = null
        var dbm: Int? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val strength = runCatching { tm.signalStrength }.getOrNull()
            bars = strength?.level
            dbm = strength?.cellSignalStrengths?.firstOrNull()?.dbm
        }

        return SignalSnapshot(
            operator = runCatching { tm.networkOperatorName }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: runCatching { tm.simOperatorName }.getOrNull().orEmpty().ifBlank { "No network" },
            networkType = networkNames[tm.dataNetworkType] ?: describe(tm.dataNetworkType),
            bars = bars,
            dbm = dbm,
            dataState = dataStateLabel(tm.dataState),
            roaming = runCatching { tm.isNetworkRoaming }.getOrDefault(false),
            simLabel = line?.label,
        )
    }

    private fun describe(type: Int): String =
        if (type == TelephonyManager.NETWORK_TYPE_UNKNOWN) "No data" else "Type $type"

    private fun dataStateLabel(state: Int): String = when (state) {
        TelephonyManager.DATA_CONNECTED -> "Connected"
        TelephonyManager.DATA_CONNECTING -> "Connecting"
        TelephonyManager.DATA_DISCONNECTED -> "Disconnected"
        TelephonyManager.DATA_SUSPENDED -> "Suspended"
        else -> "Unknown"
    }
}
