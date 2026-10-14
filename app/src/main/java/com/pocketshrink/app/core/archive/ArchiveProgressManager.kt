package com.pocketshrink.app.core.archive

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ZIP 아카이브 압축 진행 상태 데이터 클래스
 */
data class ArchiveProgressState(
    val isCompressing: Boolean = false,
    val progressPercentage: Float = 0f,
    val currentFileName: String = "",
    val currentCount: Int = 0,
    val totalCount: Int = 0,
    val targetFolderName: String = "",
    val isMinimized: Boolean = false,
    val completedArchiveName: String? = null,
    val savedBytes: Long = 0L
)

/**
 * 전역 싱글톤 아카이브 압축 진행률 관리자
 * UI(모달 다이얼로그, 하단 미니 플로팅 바)와 Core 압축 엔진 간 비동기 상태 중계
 */
@Singleton
class ArchiveProgressManager(
    private val notificationHandler: ArchiveNotificationHandler?
) {
    @Inject
    constructor(notificationHelper: ArchiveNotificationHelper) : this(notificationHelper as ArchiveNotificationHandler?)

    constructor() : this(null)

    private val _progressState = MutableStateFlow(ArchiveProgressState())
    val progressState: StateFlow<ArchiveProgressState> = _progressState.asStateFlow()

    fun startCompression(folderName: String, totalCount: Int) {
        _progressState.update {
            ArchiveProgressState(
                isCompressing = true,
                progressPercentage = 0f,
                currentFileName = "",
                currentCount = 0,
                totalCount = totalCount,
                targetFolderName = folderName,
                isMinimized = false
            )
        }
        notificationHandler?.updateProgress(folderName, 0, totalCount, 0f, "준비 중...")
    }

    fun updateProgress(current: Int, total: Int, fileName: String, percentage: Float) {
        val targetFolder = _progressState.value.targetFolderName
        _progressState.update { state ->
            if (!state.isCompressing) state
            else state.copy(
                currentCount = current,
                totalCount = total,
                currentFileName = fileName,
                progressPercentage = percentage.coerceIn(0f, 1f)
            )
        }
        notificationHandler?.updateProgress(targetFolder, current, total, percentage, fileName)
    }

    fun setMinimized(minimized: Boolean) {
        _progressState.update { it.copy(isMinimized = minimized) }
    }

    fun finishCompression(archiveName: String, savedBytes: Long) {
        _progressState.update {
            it.copy(
                isCompressing = false,
                progressPercentage = 1f,
                completedArchiveName = archiveName,
                savedBytes = savedBytes,
                isMinimized = false
            )
        }
        notificationHandler?.showCompleted(archiveName, savedBytes)
    }

    fun showFailed(archiveName: String, errorMessage: String) {
        _progressState.update { ArchiveProgressState() }
        notificationHandler?.showFailed(archiveName, errorMessage)
    }

    fun reset() {
        _progressState.update { ArchiveProgressState() }
        notificationHandler?.cancel()
    }
}
