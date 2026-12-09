package dev.uzair.myscom.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receivedAt: Long,
    val sender: String,
    val rawText: String,
    val balance: Double?,
    val balanceExpiry: Long?,
    val confidence: Int,
)

@Entity(
    tableName = "buckets",
    foreignKeys = [
        ForeignKey(
            entity = SnapshotEntity::class,
            parentColumns = ["id"],
            childColumns = ["snapshotId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("snapshotId")],
)
data class BucketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val snapshotId: Long,
    val rawName: String,
    val bundleName: String,
    val category: String,
    val remaining: Long,
    val unit: String,
    val expiry: Long?,
)

data class SnapshotWithBuckets(
    @Embedded val snapshot: SnapshotEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "snapshotId",
    )
    val buckets: List<BucketEntity>,
)
