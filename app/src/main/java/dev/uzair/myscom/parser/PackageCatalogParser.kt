package dev.uzair.myscom.parser

import dev.uzair.myscom.data.model.TelecomPackage
import org.json.JSONArray

/**
 * The guide site returns every network it covers, plus roundup articles that
 * look like packages. Keep only single SCOM offers with a real price, an
 * activation code and at least one allowance.
 */
object PackageCatalogParser {

    private val aggregateHints = listOf(
        "packages",
        "all scom",
        "best picks",
        "balance check",
    )

    fun parse(json: String): List<TelecomPackage> {
        val array = JSONArray(json)
        val packages = ArrayList<TelecomPackage>(array.length())

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            if (!item.optString("net").equals("scom", ignoreCase = true)) continue

            val title = item.optString("title").trim()
            val code = item.optString("code").trim()
            val price = item.optDouble("price", 0.0)

            if (title.isEmpty() || price <= 0) continue
            if (code.isEmpty() || !code.startsWith("*")) continue
            if (aggregateHints.any { title.contains(it, ignoreCase = true) }) continue

            val dataMb = item.optLong("mb", 0)
            val onNet = item.optInt("min", 0)
            val offNet = item.optInt("off", 0)
            val sms = item.optInt("sms", 0)
            if (dataMb == 0L && onNet == 0 && offNet == 0 && sms == 0) continue

            packages += TelecomPackage(
                id = item.optLong("id"),
                title = title,
                price = price,
                dataMb = dataMb,
                onNetMinutes = onNet,
                offNetMinutes = offNet,
                sms = sms,
                days = item.optInt("days", 0),
                period = item.optString("per").trim(),
                kind = item.optString("kind").trim(),
                code = code,
                url = item.optString("url").trim(),
            )
        }

        return packages.sortedWith(
            compareBy<TelecomPackage> { it.price }.thenBy { it.dataMb },
        )
    }
}
