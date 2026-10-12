package com.pocketshrink.app.domain.model

/**
 * 미디어스토어 및 로컬 스토리지 동기화 실시간 진행 상태
 */
sealed interface SyncProgress {
    data object Idle : SyncProgress

    data class Scanning(
        val message: String = "기기 내 사진 검색 중..."
    ) : SyncProgress

    data class Saving(
        val current: Int,
        val total: Int,
        val percentage: Float
    ) : SyncProgress

    data class Organizing(
        val message: String = "앨범 및 저장 공간 분석 중..."
    ) : SyncProgress

    data object Completed : SyncProgress
}
