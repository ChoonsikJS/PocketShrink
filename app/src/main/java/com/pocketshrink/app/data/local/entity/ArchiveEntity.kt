package com.pocketshrink.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.ArchiveItem

@Entity(
    tableName = "archives",
    indices = [
        Index(value = ["absolute_path"], unique = true),
        Index(value = ["bucket_id"])
    ]
)
data class ArchiveEntity(
    @PrimaryKey
    @ColumnInfo(name = "archive_id")
    val archiveId: String,

    @ColumnInfo(name = "file_name")
    val fileName: String,

    @ColumnInfo(name = "absolute_path")
    val absolutePath: String,

    @ColumnInfo(name = "bucket_id")
    val bucketId: String,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "original_total_size_bytes")
    val originalTotalSizeBytes: Long,

    @ColumnInfo(name = "compressed_size_bytes")
    val compressedSizeBytes: Long,

    @ColumnInfo(name = "compression_ratio")
    val compressionRatio: Float,

    @ColumnInfo(name = "item_count")
    val itemCount: Int,

    @ColumnInfo(name = "crc32_checksum")
    val crc32Checksum: Long,

    @ColumnInfo(name = "is_encrypted", defaultValue = "0")
    val isEncrypted: Boolean = false,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    fun toDomain(): Archive = Archive(
        archiveId = archiveId,
        fileName = fileName,
        absolutePath = absolutePath,
        bucketId = bucketId,
        bucketName = bucketName,
        originalTotalSizeBytes = originalTotalSizeBytes,
        compressedSizeBytes = compressedSizeBytes,
        compressionRatio = compressionRatio,
        itemCount = itemCount,
        crc32Checksum = crc32Checksum,
        isEncrypted = isEncrypted,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun Archive.toEntity(): ArchiveEntity = ArchiveEntity(
    archiveId = archiveId,
    fileName = fileName,
    absolutePath = absolutePath,
    bucketId = bucketId,
    bucketName = bucketName,
    originalTotalSizeBytes = originalTotalSizeBytes,
    compressedSizeBytes = compressedSizeBytes,
    compressionRatio = compressionRatio,
    itemCount = itemCount,
    crc32Checksum = crc32Checksum,
    isEncrypted = isEncrypted,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(
    tableName = "archive_items",
    indices = [
        Index(value = ["archive_id"]),
        Index(value = ["entry_name"])
    ]
)
data class ArchiveItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "archive_item_id")
    val archiveItemId: String,

    @ColumnInfo(name = "archive_id")
    val archiveId: String,

    @ColumnInfo(name = "entry_name")
    val entryName: String,

    @ColumnInfo(name = "original_media_store_id")
    val originalMediaStoreId: Long? = null,

    @ColumnInfo(name = "uncompressed_size_bytes")
    val uncompressedSizeBytes: Long,

    @ColumnInfo(name = "compressed_size_bytes")
    val compressedSizeBytes: Long,

    @ColumnInfo(name = "crc32")
    val crc32: Long,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "width", defaultValue = "0")
    val width: Int = 0,

    @ColumnInfo(name = "height", defaultValue = "0")
    val height: Int = 0,

    @ColumnInfo(name = "date_taken_epoch_ms")
    val dateTakenEpochMs: Long
) {
    fun toDomain(): ArchiveItem = ArchiveItem(
        archiveItemId = archiveItemId,
        archiveId = archiveId,
        entryName = entryName,
        originalMediaStoreId = originalMediaStoreId,
        uncompressedSizeBytes = uncompressedSizeBytes,
        compressedSizeBytes = compressedSizeBytes,
        crc32 = crc32,
        mimeType = mimeType,
        width = width,
        height = height,
        dateTakenEpochMs = dateTakenEpochMs
    )
}
