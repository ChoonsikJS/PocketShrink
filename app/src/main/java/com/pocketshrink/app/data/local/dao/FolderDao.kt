package com.pocketshrink.app.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pocketshrink.app.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

data class FolderWithRealtimeCount(
    @Embedded val folder: FolderEntity,
    @ColumnInfo(name = "realtime_photo_count") val realtimePhotoCount: Int,
    @ColumnInfo(name = "realtime_total_size") val realtimeTotalSize: Long,
    @ColumnInfo(name = "latest_photo_uri") val latestPhotoUri: String?
)

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY is_pinned DESC, bucket_name ASC")
    fun getAllFoldersFlow(): Flow<List<FolderEntity>>

    @Query("""
        SELECT f.*, 
               COUNT(p.media_store_id) AS realtime_photo_count,
               COALESCE(SUM(p.size_bytes), 0) AS realtime_total_size,
               (
                   SELECT uri_string 
                   FROM photos 
                   WHERE (bucket_id = f.bucket_id OR (f.bucket_name != '' AND bucket_name = f.bucket_name)) 
                     AND is_trash_pending = 0 
                     AND is_archived = 0 
                   ORDER BY date_taken_epoch_ms DESC 
                   LIMIT 1
               ) AS latest_photo_uri
        FROM folders f
        LEFT JOIN photos p 
          ON (p.bucket_id = f.bucket_id OR (f.bucket_name != '' AND p.bucket_name = f.bucket_name)) 
         AND p.is_trash_pending = 0 
         AND p.is_archived = 0
        GROUP BY f.bucket_id
        ORDER BY f.is_pinned DESC, f.bucket_name ASC
    """)
    fun getAllFoldersWithRealtimeCountFlow(): Flow<List<FolderWithRealtimeCount>>

    @Query("SELECT * FROM folders WHERE bucket_id = :bucketId")
    suspend fun getFolderById(bucketId: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE custom_category_tag = :tag ORDER BY bucket_name ASC")
    fun getFoldersByTagFlow(tag: String): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<FolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<FolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("UPDATE folders SET is_pinned = :isPinned WHERE bucket_id = :bucketId")
    suspend fun updatePinned(bucketId: String, isPinned: Boolean)

    @Query("UPDATE folders SET custom_category_tag = :tag WHERE bucket_id = :bucketId")
    suspend fun updateCategoryTag(bucketId: String, tag: String?)

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE bucket_id = :bucketId")
    suspend fun deleteFolderById(bucketId: String)

    @Query("DELETE FROM folders WHERE bucket_id NOT IN (:activeBucketIds)")
    suspend fun deleteFoldersNotIn(activeBucketIds: List<String>)

    @Query("DELETE FROM folders WHERE bucket_id IN (:bucketIds)")
    suspend fun deleteFoldersByIds(bucketIds: List<String>)

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()
}
