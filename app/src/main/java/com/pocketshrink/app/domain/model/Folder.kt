package com.pocketshrink.app.domain.model

/**
 * 도메인 레이어의 앨범/폴더 모델
 */
data class Folder(
    val bucketId: String,
    val bucketName: String,
    val relativePath: String,
    val photoCount: Int,
    val totalSizeBytes: Long,
    val coverPhotoUri: String?,
    val customCategoryTag: FolderCategoryTag? = null,
    val isPinned: Boolean = false,
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
) {
    val name: String get() = bucketName.ifBlank { "기본 저장소" }
    val formattedSize: String get() = formattedTotalSize

    val formattedTotalSize: String
        get() = when {
            totalSizeBytes < 1024 -> "$totalSizeBytes B"
            totalSizeBytes < 1024 * 1024 -> String.format("%.1f KB", totalSizeBytes / 1024.0)
            totalSizeBytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", totalSizeBytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", totalSizeBytes / (1024.0 * 1024.0 * 1024.0))
        }
}

/**
 * 사용자 지정 카테고리 태그
 */
enum class FolderCategoryTag(val displayName: String) {
    TRIP("여행"),
    STUDY("공부/강의"),
    RECEIPT("영수증/문서"),
    WORK("업무"),
    DAILY("일상/기타")
}
