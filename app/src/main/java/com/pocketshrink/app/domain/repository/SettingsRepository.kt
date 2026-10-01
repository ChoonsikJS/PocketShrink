package com.pocketshrink.app.domain.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * 압축 파일 저장 위치 모드
 */
enum class ArchiveLocationMode(val title: String, val description: String) {
    IN_FOLDER("기존 사진 폴더에 저장", "압축된 사진이 원래 있던 폴더 안에 .zip 아카이브를 생성합니다."),
    DEDICATED_FOLDER("전용 보관함 폴더에 저장", "/sdcard/PocketShrink/Archives/ 폴더에 모아서 보관합니다.")
}

interface SettingsRepository {
    /**
     * .thumbnails 등 점(.)으로 시작하는 시스템 숨김 폴더 표시 여부 (기본값: false)
     */
    val showHiddenFolders: StateFlow<Boolean>

    /**
     * 압축 파일 기본 저장 위치 모드 (기본값: IN_FOLDER)
     */
    val archiveLocationMode: StateFlow<ArchiveLocationMode>

    /**
     * 정리(스와이프 및 추천 정리)에서 제외할 보호 폴더의 bucketId 목록
     */
    val excludedBucketIds: StateFlow<Set<String>>

    suspend fun setShowHiddenFolders(show: Boolean)

    suspend fun setArchiveLocationMode(mode: ArchiveLocationMode)

    suspend fun setExcludedBucketIds(bucketIds: Set<String>)

    suspend fun toggleExcludeBucket(bucketId: String)
}
