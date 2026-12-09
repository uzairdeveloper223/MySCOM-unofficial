package dev.uzair.myscom.parser

import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BucketUnit
import dev.uzair.myscom.data.model.BundleBucket
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Parses the SMS that SCOM sends from 1234 after *125#. The message mixes the
 * balance with bundle lines, and the unit is glued to the bucket name:
 *
 * `Monthly_Ultra_Data162309 Expiry Date 02-01-2027 00:00:00.`
 */
object ScomSmsParser {

    private val balanceRegex = Regex(
        """(?:current\s+)?balance\s+is\s+Rs:?\s*([0-9]+(?:\.[0-9]+)?)""",
        RegexOption.IGNORE_CASE,
    )

    private val expiryRegex = Regex(
        """Expiry Date\s+(\d{2}-\d{2}-\d{4} \d{2}:\d{2}:\d{2})""",
    )

    private val bucketRegex = Regex(
        """^\s*([A-Za-z][A-Za-z_]*?)(\d+)\s+Expiry Date\s+(\d{2}-\d{2}-\d{4} \d{2}:\d{2}:\d{2})""",
        setOf(RegexOption.MULTILINE),
    )

    private val dateFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")

    fun parse(raw: String, sender: String, receivedAt: Instant): AccountSnapshot? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        val balanceMatch = balanceRegex.find(text)
        val balance = balanceMatch?.groupValues?.get(1)?.toDoubleOrNull()
        val balanceExpiry = balanceMatch?.let { parseBalanceExpiry(text, it.range.last) }

        val buckets = bucketRegex.findAll(text)
            .mapNotNull { match ->
                val name = match.groupValues[1]
                val amount = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val expiry = match.groupValues[3].toInstantOrNull() ?: return@mapNotNull null
                val type = classify(name)
                BundleBucket(
                    rawName = name,
                    bundleName = type.bundleName,
                    category = type.category,
                    remaining = amount,
                    unit = type.unit,
                    expiry = expiry,
                )
            }
            .toList()

        if (balance == null && buckets.isEmpty()) return null

        return AccountSnapshot(
            receivedAt = receivedAt,
            sender = sender,
            rawText = text,
            balance = balance,
            balanceExpiry = balanceExpiry,
            confidence = when {
                balance != null && buckets.isNotEmpty() -> 2
                balance != null -> 2
                buckets.isNotEmpty() -> 1
                else -> 0
            },
            buckets = buckets,
        )
    }

    /** The balance expiry sits on the balance line, before the first bundle line. */
    private fun parseBalanceExpiry(text: String, afterBalance: Int): Instant? {
        val lineEnd = text.indexOf('\n', afterBalance).let { if (it < 0) text.length else it }
        if (lineEnd <= afterBalance) return null
        return expiryRegex.find(text.substring(afterBalance, lineEnd))
            ?.groupValues?.get(1)
            ?.toInstantOrNull()
    }

    private data class Classification(
        val category: BucketCategory,
        val unit: BucketUnit,
        val bundleName: String,
    )

    private fun classify(name: String): Classification {
        val lower = name.lowercase()
        return when {
            lower.endsWith("_data") -> Classification(
                category = BucketCategory.DATA,
                unit = BucketUnit.MB,
                bundleName = cleanName(name.dropLast("_data".length)),
            )

            lower.endsWith("_onnet_minutes") -> Classification(
                category = BucketCategory.ONNET_MINUTES,
                unit = BucketUnit.MINUTES,
                bundleName = cleanName(name.dropLast("_onnet_minutes".length)),
            )

            lower.endsWith("_offnet_minutes") -> Classification(
                category = BucketCategory.OFFNET_MINUTES,
                unit = BucketUnit.MINUTES,
                bundleName = cleanName(name.dropLast("_offnet_minutes".length)),
            )

            lower.endsWith("_sms") -> Classification(
                category = BucketCategory.SMS,
                unit = BucketUnit.SMS,
                bundleName = cleanName(name.dropLast("_sms".length)),
            )

            else -> Classification(
                category = BucketCategory.OTHER,
                unit = BucketUnit.COUNT,
                bundleName = cleanName(name),
            )
        }
    }

    private fun cleanName(raw: String): String =
        raw.replace('_', ' ').trim().replace(Regex("\\s+"), " ")

    private fun String.toInstantOrNull(): Instant? = try {
        LocalDateTime.parse(this, dateFormat).atZone(ZoneId.systemDefault()).toInstant()
    } catch (_: DateTimeParseException) {
        null
    }
}
