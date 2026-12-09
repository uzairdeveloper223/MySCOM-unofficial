package dev.uzair.myscom.data

import dev.uzair.myscom.data.model.TelecomPackage
import kotlin.math.ceil

/**
 * Answers one question: for this much data a month, which monthly package is the
 * cheapest way to cover it, buying as many as needed?
 */
object PlanPicker {

    data class Fit(
        val pkg: TelecomPackage,
        val packages: Int,
        val total: Double,
    ) {
        val totalLabel: String
            get() = if (packages == 1) {
                "Rs ${dev.uzair.myscom.util.Formatters.money(total)}"
            } else {
                "$packages × Rs ${dev.uzair.myscom.util.Formatters.money(pkg.price)}"
                    .plus(" = Rs ${dev.uzair.myscom.util.Formatters.money(total)}")
            }
    }

    fun monthlyFits(
        packages: List<TelecomPackage>,
        needGb: Double,
        limit: Int = 3,
    ): List<Fit> {
        if (needGb <= 0) return emptyList()

        return packages
            .filter { it.dataMb > 0 && isMonthLong(it) }
            .map { pkg ->
                val count = ceil(needGb / pkg.dataGb).toInt().coerceAtLeast(1)
                Fit(pkg = pkg, packages = count, total = count * pkg.price)
            }
            .distinctBy { it.pkg.price to it.pkg.dataMb }
            .sortedWith(
                compareBy<Fit> { it.total }
                    .thenBy { it.pkg.pricePerGb ?: Double.MAX_VALUE }
                    .thenBy { it.pkg.dataMb },
            )
            .take(limit)
    }

    private fun isMonthLong(pkg: TelecomPackage): Boolean =
        pkg.days in 28..31 || pkg.period.contains("month", ignoreCase = true)
}
