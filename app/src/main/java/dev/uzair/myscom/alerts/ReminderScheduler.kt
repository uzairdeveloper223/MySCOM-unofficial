package dev.uzair.myscom.alerts

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dev.uzair.myscom.settings.AppSettings
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * One quiet alarm a day at 09:00 while expiry reminders are on. It is inexact on
 * purpose: a reminder that lands ten minutes late is fine, and this avoids the
 * exact-alarm permission.
 */
object ReminderScheduler {

    const val ACTION = "dev.uzair.myscom.action.EXPIRY_REMINDER"
    private const val REQUEST = 4105
    private val RUN_AT = LocalTime.of(9, 0)

    fun sync(context: Context) {
        val app = context.applicationContext
        val manager = app.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(app)
        if (!AppSettings.get(app).alerts.value.expiryReminders) {
            manager.cancel(pending)
            return
        }
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextRun(ZonedDateTime.now()).toInstant().toEpochMilli(),
            pending,
        )
    }

    fun nextRun(now: ZonedDateTime): ZonedDateTime {
        val today = now.toLocalDate().atTime(RUN_AT).atZone(now.zone)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
