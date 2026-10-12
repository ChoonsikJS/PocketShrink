package com.pocketshrink.app.data.local.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.pocketshrink.app.data.local.entity.PhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Query("SELECT * FROM photos WHERE is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getAllActivePhotosPaging(): PagingSource<Int, PhotoEntity>

    @Query("SELECT * FROM photos WHERE is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getAllActivePhotosFlow(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getAllPhotosFlow(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 AND date_taken_epoch_ms >= :startEpochMs AND date_taken_epoch_ms <= :endEpochMs ORDER BY date_taken_epoch_ms DESC")
    suspend fun getActivePhotosInDateRange(startEpochMs: Long, endEpochMs: Long): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 ORDER BY date_taken_epoch_ms DESC LIMIT :limit")
    suspend fun getRecentActivePhotos(limit: Int = 100): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE (bucket_id = :bucketId OR (:folderName IS NOT NULL AND bucket_name = :folderName)) AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC LIMIT :limit")
    suspend fun getRecentActivePhotosByBucket(bucketId: String, folderName: String? = null, limit: Int = 150): List<PhotoEntity>

    @Query("""
        SELECT * FROM photos 
        WHERE (
            bucket_id = :bucketId 
            OR (:folderName IS NOT NULL AND :folderName != '' AND bucket_name = :folderName)
        ) 
        AND is_trash_pending = 0 
        AND is_archived = 0 
        ORDER BY date_taken_epoch_ms DESC
    """)
    fun getPhotosByBucketPaging(bucketId: String, folderName: String? = null): PagingSource<Int, PhotoEntity>

    @Query("""
        SELECT * FROM photos 
        WHERE (
            bucket_id = :bucketId 
            OR (:folderName IS NOT NULL AND :folderName != '' AND bucket_name = :folderName)
        ) 
        AND is_trash_pending = 0 
        AND is_archived = 0 
        ORDER BY date_taken_epoch_ms DESC
    """)
    fun getPhotosByBucketFlow(bucketId: String, folderName: String? = null): Flow<List<PhotoEntity>>

    @Query("""
        SELECT * FROM photos 
        WHERE (
            bucket_id = :bucketId 
            OR (:folderName IS NOT NULL AND :folderName != '' AND bucket_name = :folderName)
        )
    """)
    suspend fun getPhotosByBucket(bucketId: String, folderName: String? = null): List<PhotoEntity>

    @Query("UPDATE photos SET bucket_id = :newBucketId, bucket_name = :newBucketName, file_path = :newFilePath WHERE media_store_id = :photoId")
    suspend fun updatePhotoBucket(photoId: Long, newBucketId: String, newBucketName: String, newFilePath: String)

    @Query("SELECT * FROM photos WHERE is_screenshot = 1 AND is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getScreenshotsFlow(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE is_screenshot = 1 AND is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 ORDER BY date_taken_epoch_ms DESC LIMIT :limit")
    suspend fun getRecentScreenshots(limit: Int = 300): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE is_favorite = 1 AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getFavoritePhotosFlow(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE is_favorite = 1 AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC LIMIT :limit")
    suspend fun getRecentFavoritePhotos(limit: Int = 150): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE cluster_hash IS NOT NULL AND cluster_hash = :clusterHash")
    suspend fun getPhotosInCluster(clusterHash: String): List<PhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<PhotoEntity>)

    @Query("UPDATE photos SET is_trash_pending = :isPending WHERE media_store_id IN (:ids)")
    suspend fun updateTrashPendingStatus(ids: List<Long>, isPending: Boolean)

    @Query("UPDATE photos SET is_trash_pending = 0, is_kept = 1 WHERE media_store_id IN (:ids)")
    suspend fun restorePhotosFromTrash(ids: List<Long>)

    @Query("UPDATE photos SET is_kept = :isKept WHERE media_store_id IN (:ids)")
    suspend fun updatePhotoKeptStatus(ids: List<Long>, isKept: Boolean)

    @Query("SELECT media_store_id FROM photos WHERE is_kept = 1")
    suspend fun getKeptPhotoIds(): List<Long>

    @Query("SELECT * FROM photos WHERE is_kept = 1 AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getKeptPhotosFlow(): Flow<List<PhotoEntity>>

    @Query("SELECT media_store_id FROM photos WHERE is_trash_pending = 1")
    suspend fun getTrashPendingPhotoIds(): List<Long>

    @Query("SELECT * FROM photos WHERE is_trash_pending = 1 ORDER BY date_taken_epoch_ms DESC")
    suspend fun getTrashPendingPhotos(): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE is_archived = 1")
    suspend fun getArchivedPhotos(): List<PhotoEntity>

    @Query("UPDATE photos SET is_archived = 1, archive_id = :archiveId WHERE media_store_id IN (:ids)")
    suspend fun markAsArchived(ids: List<Long>, archiveId: String)

    @Query("UPDATE photos SET is_archived = 0, archive_id = NULL WHERE media_store_id IN (:ids)")
    suspend fun unmarkArchived(ids: List<Long>)

    @Query("UPDATE photos SET is_archived = 0, archive_id = NULL WHERE archive_id = :archiveId")
    suspend fun unmarkArchivedByArchiveId(archiveId: String)

    @Query("UPDATE photos SET is_archived = 0, archive_id = NULL WHERE archive_id = :archiveId AND file_name IN (:fileNames)")
    suspend fun unmarkArchivedByFileNames(archiveId: String, fileNames: List<String>)

    @Query("SELECT * FROM photos WHERE media_store_id IN (:ids)")
    suspend fun getPhotosByIds(ids: List<Long>): List<PhotoEntity>

    @Query("DELETE FROM photos WHERE media_store_id IN (:ids)")
    suspend fun deletePhotosByIds(ids: List<Long>)

    @Query("DELETE FROM photos WHERE bucket_id = :bucketId")
    suspend fun deletePhotosByBucket(bucketId: String)

    @Query("DELETE FROM photos WHERE media_store_id NOT IN (:activeIds)")
    suspend fun deletePhotosNotIn(activeIds: List<Long>)

    @Query("DELETE FROM photos WHERE last_scanned_session_id != :currentSessionId AND last_scanned_session_id < :graceThreshold AND is_trash_pending = 0 AND is_archived = 0")
    suspend fun deletePhotosNotScannedInSession(currentSessionId: Long, graceThreshold: Long): Int

    @Query("UPDATE photos SET last_scanned_session_id = :sessionId WHERE media_store_id IN (:ids)")
    suspend fun updateScanSessionId(ids: List<Long>, sessionId: Long)

    @Query("DELETE FROM photos")
    suspend fun deleteAllPhotos()
}
