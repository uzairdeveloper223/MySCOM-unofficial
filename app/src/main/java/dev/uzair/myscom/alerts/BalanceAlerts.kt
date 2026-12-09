package dev.uzair.myscom.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.uzair.myscom.MainActivity
import dev.uzair.myscom.R
import dev.uzair.myscom.data.SnapshotRepository
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.settings.AppSettings
import dev.uzair.myscom.util.Formatters
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId

/**
 * The two alerts promised in Settings: a low balance after a check, and a nudge
 * the day before a bundle runs out. Both stay silent unless the user turned them
 * on, and both are local notifications only.
 */
object BalanceAlerts {

    private const val CHANNEL_ID = "alerts"
    private const val ID_LOW_BALANCE = 1001
    private const val ID_EXPIRY = 1002

    private const val PREFS = "alerts"
    private const val KEY_LAST_LOW_AT = "last_low_at"
    private const val KEY_LAST_LOW_BALANCE = "last_low_balance"
    private const val KEY_REMINDED = "reminded_keys"

    /** Called after a check is stored, from every path into the database. */
    fun onSnapshotSaved(context: Context, snapshot: AccountSnapshot) {
        val app = context.applicationContext
        val alerts = AppSettings.get(app).alerts.value
        if (!alerts.lowBalance) return
        val balance = snapshot.balance ?: return
        if (!AlertRules.isLow(balance, alerts.lowBalanceThreshold)) return
        if (!canNotify(app)) return

        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastBalance = prefs.getString(KEY_LAST_LOW_BALANCE, null)?.toDoubleOrNull()
        val lastAt = prefs.getLong(KEY_LAST_LOW_AT, 0L)
        if (!AlertRules.shouldNotifyLow(balance, alerts.lowBalanceThreshold, lastBalance, lastAt, now)) {
            return
        }

        prefs.edit()
            .putLong(KEY_LAST_LOW_AT, now)
            .putString(KEY_LAST_LOW_BALANCE, balance.toString())
            .apply()

        post(
            context = app,
            id = ID_LOW_BALANCE,
            title = "Balance is low",
            text = "Rs ${Formatters.money(balance)} left, below your Rs ${alerts.lowBalanceThreshold} alert.",
        )
    }

    /**
     * Runs from the daily alarm. Reads the newest snapshot, so it works even when
     * the app has not been opened that day.
     */
    suspend fun checkExpiry(context: Context, today: LocalDate = LocalDate.now()) {
        val app = context.applicationContext
        val alerts = AppSettings.get(app).alerts.value
        if (!alerts.expiryReminders) return

        val snapshot = runCatching { SnapshotRepository(app).latest.first() }.getOrNull()
        val due = AlertRules.expiringBundles(snapshot, ZoneId.systemDefault(), today)
        if (due.isEmpty()) return

        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val already = prefs.getStringSet(KEY_REMINDED, emptySet()).orEmpty()
        val fresh = due.filter { it.key !in already }
        if (fresh.isEmpty()) return
        if (!canNotify(app)) return

        // Keys carry their date, so replacing the set also drops last week's.
        prefs.edit().putStringSet(KEY_REMINDED, fresh.map { it.key }.toSet()).apply()

        val notice = AlertRules.expiryNotice(fresh) ?: return
        post(
            context = app,
            id = ID_EXPIRY,
            title = notice.title,
            text = notice.text,
        )
    }

    @SuppressLint("MissingPermission") // canNotify() checks POST_NOTIFICATIONS first.
    private fun post(context: Context, id: Int, title: String, text: String) {
        ensureChannel(context)
        val intent = openHomeIntent(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_alerts)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(intent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    private fun openHomeIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .putExtra("destination", "home"),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Balance alerts",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Low balance and bundle expiry, from checks stored on this phone."
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun canNotify(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
