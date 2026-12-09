package dev.uzair.myscom.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SnapshotEntity::class, BucketEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MyScomDatabase : RoomDatabase() {

    abstract fun snapshotDao(): SnapshotDao

    companion object {
        @Volatile
        private var instance: MyScomDatabase? = null

        fun get(context: Context): MyScomDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyScomDatabase::class.java,
                    "myscom.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
