package dev.uzair.myscom.telephony

import android.app.AppOpsManager
import android.content.Context
import android.net.ConnectivityManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.os.Process
import android.provider.Settings
import java.time.Instant
import java.time.ZoneId

/**
 * Device-wide mobile usage for the calendar month. Android needs a separate
 * "usage access" grant for this; without it we show nothing rather than a
 * misleading number from another source.
 */
object DataUsageReader {

    data class Usage(
        val mobileBytes: Long,
        val start: Instant,
        val end: Instant,
    )

    fun hasAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun thisMonth(context: Context, now: Instant = Instant.now()): Usage? {
        if (!hasAccess(context)) return null
        val zone = ZoneId.systemDefault()
        val start = now.atZone(zone)
            .toLocalDate()
            .withDayOfMonth(1)
            .atStartOfDay(zone)
            .toInstant()

        val manager = context.getSystemService(NetworkStatsManager::class.java)
            ?: return null
        val bucket: NetworkStats.Bucket = try {
            @Suppress("DEPRECATION")
            manager.querySummaryForDevice(
                ConnectivityManager.TYPE_MOBILE,
                null,
                start.toEpochMilli(),
                now.toEpochMilli(),
            )
        } catch (_: Exception) {
            return null
        }
        return Usage(
            mobileBytes = bucket.rxBytes + bucket.txBytes,
            start = start,
            end = now,
        )
    }

    fun openSettings(context: Context) {
        val intent = android.content.Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
