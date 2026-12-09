package dev.uzair.myscom.data.model

import java.time.Instant

enum class BucketCategory {
    DATA,
    ONNET_MINUTES,
    OFFNET_MINUTES,
    SMS,
    OTHER,
}

enum class BucketUnit {
    MB,
    MINUTES,
    SMS,
    COUNT,
}

data class BundleBucket(
    val rawName: String,
    val bundleName: String,
    val category: BucketCategory,
    val remaining: Long,
    val unit: BucketUnit,
    val expiry: Instant?,
)

data class AccountSnapshot(
    val id: Long = 0,
    val receivedAt: Instant,
    val sender: String,
    val rawText: String,
    val balance: Double?,
    val balanceExpiry: Instant?,
    val confidence: Int,
    val buckets: List<BundleBucket> = emptyList(),
) {
    val hasBalance: Boolean get() = balance != null || buckets.isNotEmpty()
    val isVerified: Boolean get() = confidence >= 2

    fun total(category: BucketCategory): Long =
        buckets.filter { it.category == category }.sumOf { it.remaining }
}

data class BundleGroup(
    val expiry: Instant?,
    val buckets: List<BundleBucket>,
) {
    fun bucket(category: BucketCategory): BundleBucket? =
        buckets.firstOrNull { it.category == category }

    fun total(category: BucketCategory): Long =
        buckets.filter { it.category == category }.sumOf { it.remaining }

    val label: String
        get() = buckets.firstOrNull()?.bundleName?.takeIf { it.isNotBlank() } ?: "Bundle"
}

fun List<BundleBucket>.groupByExpiry(): List<BundleGroup> =
    groupBy { it.expiry }
        .map { (expiry, buckets) ->
            BundleGroup(
                expiry = expiry,
                buckets = buckets.sortedBy { it.category.ordinal },
            )
        }
        .sortedWith { a, b -> compareExpiry(a.expiry, b.expiry) }

fun compareExpiry(a: Instant?, b: Instant?): Int = when {
    a == null && b == null -> 0
    a == null -> 1
    b == null -> -1
    else -> a.compareTo(b)
}
