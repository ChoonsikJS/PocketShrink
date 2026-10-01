package com.pocketshrink.app.domain.model

import android.net.Uri

/**
 * 도메인 레이어의 핵심 사진 모델
 */
data class Photo(
    val id: Long,
    val uri: Uri,
    val filePath: String = "",
    val fileName: String,
    val bucketId: String,
    val bucketName: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val dateTakenEpochMs: Long,
    val isScreenshot: Boolean = false,
    val clusterHash: String? = null,
    val isTrashPending: Boolean = false,
    val isArchived: Boolean = false,
    val archiveId: String? = null,
    val isKept: Boolean = false,
    val isFavorite: Boolean = false
) {
    val formattedSize: String
        get() = when {
            sizeBytes < 1024 -> "$sizeBytes B"
            sizeBytes < 1024 * 1024 -> String.format("%.1f KB", sizeBytes / 1024.0)
            else -> String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }
}
