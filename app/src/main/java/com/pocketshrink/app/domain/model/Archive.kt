package com.pocketshrink.app.domain.model

/**
 * 인폴더 압축 아카이브 도메인 모델
 */
data class Archive(
    val archiveId: String,
    val fileName: String,
    val absolutePath: String,
    val bucketId: String,
    val bucketName: String,
    val originalTotalSizeBytes: Long,
    val compressedSizeBytes: Long,
    val compressionRatio: Float,
    val itemCount: Int,
    val crc32Checksum: Long,
    val isEncrypted: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    val archiveName: String
        get() = fileName.removeSuffix(".zip")

    val photoCount: Int
        get() = itemCount

    val formattedCompressedSize: String
        get() = when {
            compressedSizeBytes < 1024 -> "$compressedSizeBytes B"
            compressedSizeBytes < 1024 * 1024 -> String.format("%.1f KB", compressedSizeBytes / 1024.0)
            else -> String.format("%.1f MB", compressedSizeBytes / (1024.0 * 1024.0))
        }

    val savedBytes: Long
        get() = (originalTotalSizeBytes - compressedSizeBytes).coerceAtLeast(0L)

    val formattedSavedSize: String
        get() = when {
            savedBytes < 1024 -> "$savedBytes B"
            savedBytes < 1024 * 1024 -> String.format("%.1f KB", savedBytes / 1024.0)
            else -> String.format("%.1f MB", savedBytes / (1024.0 * 1024.0))
        }

    val formattedRatioPercentage: String
        get() = String.format("%.1f%%", compressionRatio * 100)
}

/**
 * 아카이브 내부 파일 엔트리 모델
 */
data class ArchiveItem(
    val archiveItemId: String,
    val archiveId: String,
    val entryName: String,
    val originalMediaStoreId: Long? = null,
    val uncompressedSizeBytes: Long,
    val compressedSizeBytes: Long,
    val crc32: Long,
    val mimeType: String,
    val width: Int = 0,
    val height: Int = 0,
    val dateTakenEpochMs: Long
)
