package com.pocketshrink.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.FolderCategoryTag

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey
    @ColumnInfo(name = "bucket_id")
    val bucketId: String,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "relative_path")
    val relativePath: String,

    @ColumnInfo(name = "photo_count", defaultValue = "0")
    val photoCount: Int = 0,

    @ColumnInfo(name = "total_size_bytes", defaultValue = "0")
    val totalSizeBytes: Long = 0L,

    @ColumnInfo(name = "cover_photo_uri")
    val coverPhotoUri: String? = null,

    @ColumnInfo(name = "custom_category_tag")
    val customCategoryTag: String? = null,

    @ColumnInfo(name = "is_pinned", defaultValue = "0")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "last_updated_epoch_ms")
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
) {
    fun toDomain(): Folder = Folder(
        bucketId = bucketId,
        bucketName = bucketName,
        relativePath = relativePath,
        photoCount = photoCount,
        totalSizeBytes = totalSizeBytes,
        coverPhotoUri = coverPhotoUri,
        customCategoryTag = customCategoryTag?.let {
            runCatching { FolderCategoryTag.valueOf(it) }.getOrNull()
        },
        isPinned = isPinned,
        lastUpdatedEpochMs = lastUpdatedEpochMs
    )
}

fun Folder.toEntity(): FolderEntity = FolderEntity(
    bucketId = bucketId,
    bucketName = bucketName,
    relativePath = relativePath,
    photoCount = photoCount,
    totalSizeBytes = totalSizeBytes,
    coverPhotoUri = coverPhotoUri,
    customCategoryTag = customCategoryTag?.name,
    isPinned = isPinned,
    lastUpdatedEpochMs = lastUpdatedEpochMs
)
