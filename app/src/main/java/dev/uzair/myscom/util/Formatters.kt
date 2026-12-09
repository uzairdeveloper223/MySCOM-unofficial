package dev.uzair.myscom.util

import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BucketUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {

    private val dayMonth = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    private val dayMonthTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.US)
    private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun dataValue(mb: Long): String = if (mb >= 1024) {
        decimal(mb / 1024.0)
    } else {
        mb.toString()
    }

    fun dataUnit(mb: Long): String = if (mb >= 1024) "GB" else "MB"

    fun dataText(mb: Long): String = "${dataValue(mb)} ${dataUnit(mb)}"

    fun compact(value: Long): String = when {
        value >= 1_000_000 -> trim(value / 1_000_000.0) + "M"
        value >= 10_000 -> trim(value / 1_000.0) + "k"
        else -> String.format(Locale.US, "%,d", value)
    }

    fun money(value: Double): String = if (value % 1.0 == 0.0) {
        String.format(Locale.US, "%,.0f", value)
    } else {
        String.format(Locale.US, "%,.1f", value)
    }

    fun date(instant: Instant?): String {
        if (instant == null) return "No expiry"
        val zoned = instant.atZone(ZoneId.systemDefault())
        val today = LocalDate.now()
        return when (zoned.toLocalDate()) {
            today -> "Today, ${zoned.format(clock)}"
            today.minusDays(1) -> "Yesterday, ${zoned.format(clock)}"
            else -> zoned.format(dayMonth)
        }
    }

    fun dateTime(instant: Instant?): String {
        if (instant == null) return "Unknown"
        return instant.atZone(ZoneId.systemDefault()).format(dayMonthTime)
    }

    fun relative(instant: Instant): String {
        val minutes = (System.currentTimeMillis() - instant.toEpochMilli()).coerceAtLeast(0) / 60_000
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "$minutes min ago"
            minutes < 60 * 24 -> "${minutes / 60} h ago"
            else -> date(instant)
        }
    }

    fun categoryLabel(category: BucketCategory): String = when (category) {
        BucketCategory.DATA -> "Data"
        BucketCategory.ONNET_MINUTES -> "On-net"
        BucketCategory.OFFNET_MINUTES -> "Off-net"
        BucketCategory.SMS -> "SMS"
        BucketCategory.OTHER -> "Other"
    }

    fun bundleValue(remaining: Long, unit: BucketUnit): Pair<String, String> = when (unit) {
        BucketUnit.MB -> dataValue(remaining) to dataUnit(remaining)
        BucketUnit.MINUTES -> compact(remaining) to "min"
        BucketUnit.SMS -> compact(remaining) to "SMS"
        BucketUnit.COUNT -> compact(remaining) to ""
    }

    private fun decimal(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(Locale.US, "%.1f", value)

    private fun trim(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(Locale.US, "%.1f", value)
}
