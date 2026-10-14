package com.pocketshrink.app.data.local.dao

import androidx.room.*
import com.pocketshrink.app.data.local.entity.ArchiveEntity
import com.pocketshrink.app.data.local.entity.ArchiveItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchiveDao {

    @Query("SELECT * FROM archives ORDER BY created_at_epoch_ms DESC")
    fun getAllArchivesFlow(): Flow<List<ArchiveEntity>>

    @Query("SELECT * FROM archives ORDER BY created_at_epoch_ms DESC")
    suspend fun getAllArchivesSync(): List<ArchiveEntity>

    @Query("""
        SELECT * FROM archives 
        WHERE bucket_id = :bucketId 
        OR (:folderName IS NOT NULL AND :folderName != '' AND bucket_name = :folderName) 
        ORDER BY created_at_epoch_ms DESC
    """)
    fun getArchivesByFolderFlow(bucketId: String, folderName: String? = null): Flow<List<ArchiveEntity>>

    @Query("""
        SELECT * FROM archives 
        WHERE bucket_id = :bucketId 
        OR (:folderName IS NOT NULL AND :folderName != '' AND bucket_name = :folderName)
    """)
    suspend fun getArchivesByBucket(bucketId: String, folderName: String? = null): List<ArchiveEntity>

    @Query("SELECT * FROM archives WHERE file_name = :fileName OR absolute_path = :path OR absolute_path LIKE '%' || :fileName LIMIT 1")
    suspend fun findArchiveByFile(fileName: String, path: String): ArchiveEntity?

    @Query("SELECT * FROM archives WHERE archive_id = :archiveId")
    suspend fun getArchiveById(archiveId: String): ArchiveEntity?

    @Query("SELECT SUM(CASE WHEN original_total_size_bytes > compressed_size_bytes THEN original_total_size_bytes - compressed_size_bytes ELSE 0 END) FROM archives")
    fun getTotalSavedBytesFlow(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArchive(archive: ArchiveEntity)

    @Delete
    suspend fun deleteArchive(archive: ArchiveEntity)

    @Update
    suspend fun updateArchive(archive: ArchiveEntity)

    @Query("SELECT * FROM archive_items WHERE archive_id = :archiveId ORDER BY date_taken_epoch_ms DESC")
    fun getItemsForArchiveFlow(archiveId: String): Flow<List<ArchiveItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArchiveItems(items: List<ArchiveItemEntity>)

    @Transaction
    suspend fun restoreScannedArchive(archive: ArchiveEntity, items: List<ArchiveItemEntity>) {
        insertArchive(archive)
        if (items.isNotEmpty()) {
            insertArchiveItems(items)
        }
    }

    @Query("DELETE FROM archive_items WHERE archive_id = :archiveId")
    suspend fun deleteItemsByArchiveId(archiveId: String)

    @Query("DELETE FROM archive_items WHERE archive_id = :archiveId AND entry_name IN (:entryNames)")
    suspend fun deleteItemsByEntryNames(archiveId: String, entryNames: List<String>)

    @Query("SELECT COUNT(*) FROM archive_items WHERE archive_id = :archiveId")
    suspend fun getItemCountForArchive(archiveId: String): Int
}

