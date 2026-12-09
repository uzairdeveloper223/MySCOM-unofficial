package dev.uzair.myscom.util

import android.content.Context
import android.content.Intent
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BucketUnit
import dev.uzair.myscom.data.model.BundleBucket
import dev.uzair.myscom.data.model.groupByExpiry

/**
 * Plain-text summary of a snapshot. Used by the share action on Home and by
 * the "copy summary" path, so it has to read well outside the app too.
 */
object SnapshotShare {

    fun text(snapshot: AccountSnapshot, simLabel: String?): String = buildString {
        appendLine("MySCOM balance")
        appendLine(Formatters.dateTime(snapshot.receivedAt))

        snapshot.balance?.let {
            appendLine()
            appendLine("Balance: Rs ${Formatters.money(it)}")
            snapshot.balanceExpiry?.let { expiry ->
                appendLine("Balance expires: ${Formatters.date(expiry)}")
            }
        }

        val data = snapshot.total(BucketCategory.DATA)
        val onNet = snapshot.total(BucketCategory.ONNET_MINUTES)
        val offNet = snapshot.total(BucketCategory.OFFNET_MINUTES)
        val sms = snapshot.total(BucketCategory.SMS)

        if (data + onNet + offNet + sms > 0) {
            appendLine()
            appendLine("Allowances")
            if (data > 0) appendLine("Data: ${Formatters.dataText(data)}")
            if (onNet > 0) appendLine("On-net: ${Formatters.compact(onNet)} min")
            if (offNet > 0) appendLine("Other networks: ${Formatters.compact(offNet)} min")
            if (sms > 0) appendLine("SMS: ${Formatters.compact(sms)}")
        }

        if (snapshot.buckets.isNotEmpty()) {
            appendLine()
            appendLine("Bundles")
            snapshot.buckets.groupByExpiry().forEach { group ->
                val expiry = group.expiry?.let { " · expires ${Formatters.date(it)}" } ?: ""
                appendLine("• ${group.label}$expiry")
                group.buckets.forEach { bucket ->
                    appendLine("   ${Formatters.categoryLabel(bucket.category)}: " + bucketAmount(bucket))
                }
            }
        }

        appendLine()
        append(
            buildString {
                append("Checked with *125#")
                simLabel?.let { append(" on $it") }
                append(" · MySCOM (unofficial)")
            },
        )
    }

    fun send(context: Context, snapshot: AccountSnapshot, simLabel: String?) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MySCOM balance")
            putExtra(Intent.EXTRA_TEXT, text(snapshot, simLabel))
        }
        context.startActivity(Intent.createChooser(intent, "Share balance"))
    }

    private fun bucketAmount(bucket: BundleBucket): String =
        when (bucket.unit) {
            BucketUnit.MB -> Formatters.dataText(bucket.remaining)
            BucketUnit.MINUTES -> "${Formatters.compact(bucket.remaining)} min"
            BucketUnit.SMS -> "${Formatters.compact(bucket.remaining)} SMS"
            BucketUnit.COUNT -> Formatters.compact(bucket.remaining)
        }
}
