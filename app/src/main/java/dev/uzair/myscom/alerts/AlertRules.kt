package dev.uzair.myscom.alerts

import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BundleGroup
import dev.uzair.myscom.data.model.groupByExpiry
import dev.uzair.myscom.util.Formatters
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The decisions behind the two alerts, kept free of Android so they can be tested
 * with plain dates.
 */
object AlertRules {

    data class ExpiringBundle(
        val key: String,
        val label: String,
        val expiresOn: LocalDate,
        val daysLeft: Long,
        val dataRemaining: Long,
    )

    data class Notice(val title: String, val text: String)

    /** A check is only an alert when it actually read a balance below the line. */
    fun isLow(balance: Double?, threshold: Int): Boolean =
        balance != null && balance < threshold

    /**
     * One notice per check is enough. We repeat only when the balance fell further
     * or half a day has passed, so five checks in a row do not buzz five times.
     */
    fun shouldNotifyLow(
        balance: Double,
        threshold: Int,
        lastNotifiedBalance: Double?,
        lastNotifiedAt: Long,
        now: Long,
        cooldownMs: Long = 12 * 60 * 60 * 1000L,
    ): Boolean {
        if (balance >= threshold) return false
        if (lastNotifiedBalance == null) return true
        if (now - lastNotifiedAt >= cooldownMs) return true
        return balance < lastNotifiedBalance - 0.009
    }

    /**
     * Bundles that expire today or tomorrow. Grouped by expiry so a bundle's four
     * allowances do not turn into four notifications.
     */
    fun expiringBundles(
        snapshot: AccountSnapshot?,
        zone: ZoneId,
        today: LocalDate,
    ): List<ExpiringBundle> {
        if (snapshot == null) return emptyList()
        return snapshot.buckets
            .groupByExpiry()
            .mapNotNull { group -> group.toExpiring(zone, today) }
            .sortedBy { it.expiresOn }
    }

    private fun BundleGroup.toExpiring(zone: ZoneId, today: LocalDate): ExpiringBundle? {
        val expiry = expiry ?: return null
        val day = expiry.atZone(zone).toLocalDate()
        val daysLeft = ChronoUnit.DAYS.between(today, day)
        if (daysLeft !in 0L..1L) return null
        return ExpiringBundle(
            key = "${label.lowercase()}|${day.toEpochDay()}",
            label = label,
            expiresOn = day,
            daysLeft = daysLeft,
            dataRemaining = total(BucketCategory.DATA),
        )
    }

    /** One notification for the whole set, so two bundles do not buzz twice. */
    fun expiryNotice(due: List<ExpiringBundle>): Notice? {
        val first = due.firstOrNull() ?: return null
        val whenText = if (first.daysLeft <= 0L) "today" else "tomorrow"
        val title = if (due.size == 1) {
            "${first.label} expires $whenText"
        } else {
            "${due.size} bundles expire $whenText"
        }
        val text = due.joinToString("\n") { bundle ->
            if (bundle.dataRemaining > 0) {
                "${bundle.label} · ${Formatters.dataText(bundle.dataRemaining)} left"
            } else {
                bundle.label
            }
        }
        return Notice(title, text)
    }
}
