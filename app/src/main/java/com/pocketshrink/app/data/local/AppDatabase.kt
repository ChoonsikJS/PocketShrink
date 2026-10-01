package com.pocketshrink.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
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
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun archiveDao(): ArchiveDao
    abstract fun folderDao(): FolderDao
}
