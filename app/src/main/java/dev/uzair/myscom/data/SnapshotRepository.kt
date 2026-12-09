package dev.uzair.myscom.data

import android.content.Context
import androidx.room.withTransaction
import dev.uzair.myscom.alerts.BalanceAlerts
import dev.uzair.myscom.data.local.BucketEntity
import dev.uzair.myscom.data.local.MyScomDatabase
import dev.uzair.myscom.data.local.SnapshotEntity
import dev.uzair.myscom.data.local.SnapshotWithBuckets
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BucketUnit
import dev.uzair.myscom.data.model.BundleBucket
import dev.uzair.myscom.data.model.compareExpiry
import dev.uzair.myscom.widget.BalanceWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

class SnapshotRepository(context: Context) {

    private val app = context.applicationContext
    private val db = MyScomDatabase.get(app)
    private val dao = db.snapshotDao()

    val recent: Flow<List<AccountSnapshot>> =
        dao.observeRecent(200).map { list -> list.map { it.toDomain() } }

    val latest: Flow<AccountSnapshot?> =
        dao.observeLatest().map { it?.toDomain() }

    /**
     * Returns the new row id, or null when the same message was already stored.
     * Callers still treat null as success: the data is already on screen.
     */
    suspend fun save(snapshot: AccountSnapshot): Long? {
        val id = db.withTransaction {
            val cutoff = snapshot.receivedAt.toEpochMilli() - DEDUPE_WINDOW_MS
            if (dao.countSameRawSince(snapshot.rawText, cutoff) > 0) {
                return@withTransaction null
            }
            insertRow(snapshot)
        }
        if (id != null) {
            runCatching { BalanceAlerts.onSnapshotSaved(app, snapshot) }
        }
        BalanceWidgetUpdater.refresh(app)
        return id
    }

    suspend fun clear() {
        dao.clear()
        BalanceWidgetUpdater.refresh(app)
    }

    /**
     * Reads a backup made by [exportJson]. Messages already in the database at
     * the same time are skipped, so restoring the same file twice is harmless.
     */
    suspend fun importJson(json: String): ImportResult {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("That file is not a MySCOM backup.", e)
        }
        if (root.optInt("format", 0) != 1) {
            throw IllegalArgumentException("That backup was written by a different version.")
        }

        val rows = root.optJSONArray("snapshots") ?: JSONArray()
        val parsed = (0 until rows.length()).mapNotNull { index ->
            runCatching { rows.getJSONObject(index).toSnapshot() }.getOrNull()
        }

        val result = db.withTransaction {
            var added = 0
            var skipped = 0
            parsed.forEach { snapshot ->
                if (dao.countSameRawSince(snapshot.rawText, snapshot.receivedAt.toEpochMilli()) > 0) {
                    skipped++
                } else {
                    insertRow(snapshot)
                    added++
                }
            }
            if (dao.count() > MAX_SNAPSHOTS) {
                dao.trimTo(MAX_SNAPSHOTS)
            }
            ImportResult(added = added, skipped = skipped)
        }
        BalanceWidgetUpdater.refresh(app)
        return result
    }

    private suspend fun insertRow(snapshot: AccountSnapshot): Long {
        val id = dao.insertSnapshot(
            SnapshotEntity(
                receivedAt = snapshot.receivedAt.toEpochMilli(),
                sender = snapshot.sender,
                rawText = snapshot.rawText,
                balance = snapshot.balance,
                balanceExpiry = snapshot.balanceExpiry?.toEpochMilli(),
                confidence = snapshot.confidence,
            ),
        )

        if (snapshot.buckets.isNotEmpty()) {
            dao.insertBuckets(
                snapshot.buckets.map { bucket ->
                    BucketEntity(
                        snapshotId = id,
                        rawName = bucket.rawName,
                        bundleName = bucket.bundleName,
                        category = bucket.category.name,
                        remaining = bucket.remaining,
                        unit = bucket.unit.name,
                        expiry = bucket.expiry?.toEpochMilli(),
                    )
                },
            )
        }

        if (dao.count() > MAX_SNAPSHOTS) {
            dao.trimTo(MAX_SNAPSHOTS)
        }
        return id
    }

    /**
     * JSON backup of every stored check. The shape is deliberately plain so a
     * future import can be written without guessing.
     */
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val rows = dao.observeRecent(MAX_SNAPSHOTS).first()

        val snapshots = JSONArray()
        rows.forEach { row ->
            val snap = row.snapshot
            val buckets = JSONArray()
            row.buckets.forEach { bucket ->
                buckets.put(
                    JSONObject()
                        .put("rawName", bucket.rawName)
                        .put("bundleName", bucket.bundleName)
                        .put("category", bucket.category)
                        .put("remaining", bucket.remaining)
                        .put("unit", bucket.unit)
                        .put(
                            "expiry",
                            bucket.expiry?.let { Instant.ofEpochMilli(it).toString() }
                                ?: JSONObject.NULL,
                        ),
                )
            }
            snapshots.put(
                JSONObject()
                    .put("receivedAt", Instant.ofEpochMilli(snap.receivedAt).toString())
                    .put("sender", snap.sender)
                    .put("rawText", snap.rawText)
                    .put("balance", snap.balance ?: JSONObject.NULL)
                    .put(
                        "balanceExpiry",
                        snap.balanceExpiry?.let { Instant.ofEpochMilli(it).toString() }
                            ?: JSONObject.NULL,
                    )
                    .put("confidence", snap.confidence)
                    .put("buckets", buckets),
            )
        }

        JSONObject()
            .put("app", "MySCOM")
            .put("format", 1)
            .put("exportedAt", Instant.now().toString())
            .put("snapshots", snapshots)
            .toString(2)
    }

    private fun JSONObject.toSnapshot(): AccountSnapshot {
        val snapshot = AccountSnapshot(
            receivedAt = Instant.parse(getString("receivedAt")),
            sender = getString("sender"),
            rawText = getString("rawText"),
            balance = optionalDouble("balance"),
            balanceExpiry = optString("balanceExpiry")
                .takeIf { it.isNotBlank() && it != "null" }
                ?.let(Instant::parse),
            confidence = optInt("confidence", 1),
        )
        require(snapshot.sender.isNotBlank() && snapshot.rawText.isNotBlank())

        val bucketsJson = optJSONArray("buckets") ?: JSONArray()
        val buckets = (0 until bucketsJson.length()).mapNotNull { index ->
            runCatching { bucketsJson.getJSONObject(index).toBucket() }.getOrNull()
        }
        return snapshot.copy(buckets = buckets)
    }

    private fun JSONObject.toBucket(): BundleBucket {
        val rawName = getString("rawName")
        require(rawName.isNotBlank())
        return BundleBucket(
            rawName = rawName,
            bundleName = optString("bundleName", rawName),
            category = runCatching { BucketCategory.valueOf(getString("category")) }
                .getOrDefault(BucketCategory.OTHER),
            remaining = optLong("remaining", 0L),
            unit = runCatching { BucketUnit.valueOf(getString("unit")) }
                .getOrDefault(BucketUnit.COUNT),
            expiry = optString("expiry")
                .takeIf { it.isNotBlank() && it != "null" }
                ?.let(Instant::parse),
        )
    }

    private fun JSONObject.optionalDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeIf { !it.isNaN() }

    private fun SnapshotWithBuckets.toDomain(): AccountSnapshot = AccountSnapshot(
        id = snapshot.id,
        receivedAt = Instant.ofEpochMilli(snapshot.receivedAt),
        sender = snapshot.sender,
        rawText = snapshot.rawText,
        balance = snapshot.balance,
        balanceExpiry = snapshot.balanceExpiry?.let(Instant::ofEpochMilli),
        confidence = snapshot.confidence,
        buckets = buckets.map { bucket ->
            BundleBucket(
                rawName = bucket.rawName,
                bundleName = bucket.bundleName,
                category = runCatching { BucketCategory.valueOf(bucket.category) }
                    .getOrDefault(BucketCategory.OTHER),
                remaining = bucket.remaining,
                unit = runCatching { BucketUnit.valueOf(bucket.unit) }
                    .getOrDefault(BucketUnit.COUNT),
                expiry = bucket.expiry?.let(Instant::ofEpochMilli),
            )
        }.sortedWith { a, b -> compareExpiry(a.expiry, b.expiry) },
    )

    private companion object {
        const val DEDUPE_WINDOW_MS = 5 * 60 * 1000L
        const val MAX_SNAPSHOTS = 500
    }
}

/** What a restore actually did, so Settings can say it plainly. */
data class ImportResult(val added: Int, val skipped: Int) {
    val summary: String
        get() = when {
            added == 0 && skipped == 0 -> "That backup had no checks in it."
            added == 0 -> "Nothing new · $skipped already in history."
            skipped == 0 -> if (added == 1) "Restored 1 check." else "Restored $added checks."
            else -> "Restored $added · $skipped already there."
        }
}
