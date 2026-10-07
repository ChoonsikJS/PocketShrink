package com.pocketshrink.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pocketshrink.app.domain.model.Photo
import android.net.Uri

@Entity(
    tableName = "photos",
    indices = [
        Index(value = ["bucket_id", "date_taken_epoch_ms"]),
        Index(value = ["bucket_id", "is_trash_pending", "is_archived", "date_taken_epoch_ms"]),
        Index(value = ["is_screenshot", "date_taken_epoch_ms"]),
        Index(value = ["cluster_hash"]),
        Index(value = ["is_archived"]),
        Index(value = ["is_trash_pending"]),
        Index(value = ["is_kept"]),
        Index(value = ["is_favorite"]),
        Index(value = ["last_scanned_session_id"])
    ]
)
data class PhotoEntity(
    @PrimaryKey
    @ColumnInfo(name = "media_store_id")
    val mediaStoreId: Long,

    @ColumnInfo(name = "uri_string")
    val uriString: String,

    @ColumnInfo(name = "file_path")
    val filePath: String,

    @ColumnInfo(name = "file_name")
    val fileName: String,

    @ColumnInfo(name = "bucket_id")
    val bucketId: String,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long,

    @ColumnInfo(name = "width")
    val width: Int,

    @ColumnInfo(name = "height")
    val height: Int,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "date_taken_epoch_ms")
    val dateTakenEpochMs: Long,

    @ColumnInfo(name = "date_modified_epoch_ms")
    val dateModifiedEpochMs: Long,

    @ColumnInfo(name = "is_screenshot", defaultValue = "0")
    val isScreenshot: Boolean = false,

    @ColumnInfo(name = "cluster_hash")
    val clusterHash: String? = null,

    @ColumnInfo(name = "is_trash_pending", defaultValue = "0")
    val isTrashPending: Boolean = false,

    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "archive_id")
    val archiveId: String? = null,

    @ColumnInfo(name = "is_kept", defaultValue = "0")
    val isKept: Boolean = false,

    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "last_scanned_session_id", defaultValue = "0")
    val lastScannedSessionId: Long = 0L
) {
    fun toDomain(): Photo = Photo(
        id = mediaStoreId,
        uri = Uri.parse(uriString),
        filePath = filePath,
        fileName = fileName,
        bucketId = bucketId,
        bucketName = bucketName,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        mimeType = mimeType,
        dateTakenEpochMs = dateTakenEpochMs,
        isScreenshot = isScreenshot,
        clusterHash = clusterHash,
        isTrashPending = isTrashPending,
        isArchived = isArchived,
        archiveId = archiveId,
        isKept = isKept,
        isFavorite = isFavorite
    )
}

fun Photo.toEntity(sessionId: Long = 0L): PhotoEntity = PhotoEntity(
    mediaStoreId = id,
    uriString = uri.toString(),
    filePath = filePath,
    fileName = fileName,
    bucketId = bucketId,
    bucketName = bucketName,
    sizeBytes = sizeBytes,
    width = width,
    height = height,
    mimeType = mimeType,
    dateTakenEpochMs = dateTakenEpochMs,
    dateModifiedEpochMs = System.currentTimeMillis(),
    isScreenshot = isScreenshot,
    clusterHash = clusterHash,
    isTrashPending = isTrashPending,
    isArchived = isArchived,
    archiveId = archiveId,
    isKept = isKept,
    isFavorite = isFavorite,
    lastScannedSessionId = sessionId
)
