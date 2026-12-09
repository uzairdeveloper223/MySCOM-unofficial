package dev.uzair.myscom.data.model

data class TelecomPackage(
    val id: Long,
    val title: String,
    val price: Double,
    val dataMb: Long,
    val onNetMinutes: Int,
    val offNetMinutes: Int,
    val sms: Int,
    val days: Int,
    val period: String,
    val kind: String,
    val code: String,
    val url: String,
) {
    val dataGb: Double get() = dataMb / 1024.0

    val pricePerGb: Double?
        get() = if (dataMb > 0 && price > 0) price / dataGb else null

    val validity: String
        get() = when {
            days > 0 -> if (days == 1) "1 day" else "$days days"
            period.isNotBlank() -> period.replaceFirstChar { it.uppercase() }
            else -> "No expiry listed"
        }

    val kindLabel: String
        get() = when (kind.lowercase()) {
            "data" -> "Internet"
            "hybrid" -> "Hybrid"
            "voice" -> "Calls"
            "sms" -> "SMS"
            else -> kind.replaceFirstChar { it.uppercase() }
        }
}
