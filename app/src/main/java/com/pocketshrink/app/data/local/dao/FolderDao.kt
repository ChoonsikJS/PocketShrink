package com.pocketshrink.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pocketshrink.app.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY is_pinned DESC, bucket_name ASC")
    fun getAllFoldersFlow(): Flow<List<FolderEntity>>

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

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()
}
