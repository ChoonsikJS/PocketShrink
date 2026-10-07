package com.pocketshrink.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pocketshrink.app.data.local.dao.ArchiveDao
import com.pocketshrink.app.data.local.dao.FolderDao
import com.pocketshrink.app.data.local.dao.PhotoDao
import com.pocketshrink.app.data.local.entity.ArchiveEntity
import com.pocketshrink.app.data.local.entity.ArchiveItemEntity
import com.pocketshrink.app.data.local.entity.FolderEntity
import com.pocketshrink.app.data.local.entity.PhotoEntity

@Database(
    entities = [
        PhotoEntity::class,
        FolderEntity::class,
        ArchiveEntity::class,
        ArchiveItemEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun archiveDao(): ArchiveDao
    abstract fun folderDao(): FolderDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE photos ADD COLUMN last_scanned_session_id INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_photos_last_scanned_session_id ON photos (last_scanned_session_id)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_photos_bucket_id_is_trash_pending_is_archived_date_taken_epoch_ms ON photos (bucket_id, is_trash_pending, is_archived, date_taken_epoch_ms)")
            }
        }
    }
}
