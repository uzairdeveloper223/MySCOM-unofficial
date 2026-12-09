package dev.uzair.myscom.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SnapshotDao {

    @Transaction
    @Query("SELECT * FROM snapshots ORDER BY receivedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SnapshotWithBuckets>>

    @Transaction
    @Query("SELECT * FROM snapshots ORDER BY receivedAt DESC LIMIT 1")
    fun observeLatest(): Flow<SnapshotWithBuckets?>

    @Insert
    suspend fun insertSnapshot(snapshot: SnapshotEntity): Long

    @Insert
    suspend fun insertBuckets(buckets: List<BucketEntity>)

    @Query(
        "SELECT COUNT(*) FROM snapshots WHERE rawText = :raw AND receivedAt >= :since",
    )
    suspend fun countSameRawSince(raw: String, since: Long): Int

    @Query("SELECT COUNT(*) FROM snapshots")
    suspend fun count(): Int

    @Query(
        "DELETE FROM snapshots WHERE id NOT IN " +
            "(SELECT id FROM snapshots ORDER BY receivedAt DESC LIMIT :keep)",
    )
    suspend fun trimTo(keep: Int)

    @Query("DELETE FROM snapshots")
    suspend fun clear()
}
