package com.pocketshrink.app.feature.hub

import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

enum class CleanupHubTab(val title: String) {
    RECENT("최근 사진"),
    MONTHLY("월별 사진"),
    ALBUMS("앨범"),
    OTHER_FOLDERS("기타 폴더")
}

data class MonthlyPhotoGroup(
    val yearMonthKey: String, // e.g. "2026-09"
    val title: String,        // e.g. "2026년 9월"
    val photoCount: Int,
    val totalSizeBytes: Long,
    val previewPhotos: List<Photo>
) {
    val formattedSize: String get() {
        return when {
            totalSizeBytes < 1024 -> "$totalSizeBytes B"
            totalSizeBytes < 1024 * 1024 -> String.format("%.1f KB", totalSizeBytes / 1024.0)
            totalSizeBytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", totalSizeBytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", totalSizeBytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}

data class CleanupHubUiState(
    val selectedTab: CleanupHubTab = CleanupHubTab.RECENT,
    val totalActivePhotosCount: Int = 0,
    val totalActivePhotosSizeBytes: Long = 0L,
    val recentPhotos: List<Photo> = emptyList(),
    val monthlyGroups: List<MonthlyPhotoGroup> = emptyList(),
    val systemAlbums: List<Folder> = emptyList(),
    val customFolders: List<Folder> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false
) : UiState {
    val formattedTotalSize: String get() {
        return when {
            totalActivePhotosSizeBytes < 1024 -> "$totalActivePhotosSizeBytes B"
            totalActivePhotosSizeBytes < 1024 * 1024 -> String.format("%.1f KB", totalActivePhotosSizeBytes / 1024.0)
            totalActivePhotosSizeBytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", totalActivePhotosSizeBytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", totalActivePhotosSizeBytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}

sealed interface CleanupHubUiEvent : UiEvent {
    data class SelectTab(val tab: CleanupHubTab) : CleanupHubUiEvent
    data object Refresh : CleanupHubUiEvent
    data object StartRecentCleanup : CleanupHubUiEvent
    data class StartMonthlyCleanup(val yearMonthKey: String, val title: String) : CleanupHubUiEvent
    data class StartFolderCleanup(val bucketId: String, val folderName: String) : CleanupHubUiEvent
    data class DeleteFolder(val bucketId: String, val folderName: String) : CleanupHubUiEvent
    data class OpenFolderDetail(val bucketId: String, val folderName: String) : CleanupHubUiEvent
}

sealed interface CleanupHubUiSideEffect : UiSideEffect {
    data object NavigateToRecentCleanup : CleanupHubUiSideEffect
    data class NavigateToMonthCleanup(val yearMonthKey: String, val title: String) : CleanupHubUiSideEffect
    data class NavigateToFolderCleanup(val bucketId: String, val folderName: String) : CleanupHubUiSideEffect
    data class NavigateToFolderDetail(val bucketId: String, val folderName: String) : CleanupHubUiSideEffect
    data class ShowToast(val message: String) : CleanupHubUiSideEffect
}

@HiltViewModel
class CleanupHubViewModel @Inject constructor(
    private val photoRepository: PhotoRepository
) : BaseViewModel<CleanupHubUiState, CleanupHubUiEvent, CleanupHubUiSideEffect>(
    initialState = CleanupHubUiState()
) {

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            setState { copy(isLoading = true) }
            runCatching { photoRepository.syncMediaStore() }

            combine(
                photoRepository.getAllActivePhotos(),
                photoRepository.getAllFolders()
            ) { photos, folders ->
                Pair(photos, folders)
            }.collect { (photos, folders) ->
                val totalBytes = photos.sumOf { it.sizeBytes }

                // 1. 최근 사진 (최신순 30장)
                val recent = photos.take(30)

                // 2. 월별 그룹화 (dateTakenEpochMs 기준 yyyy-MM)
                val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
                val monthDisplayFormat = SimpleDateFormat("yyyy년 M월", Locale.KOREAN)

                val monthly = photos
                    .groupBy { photo ->
                        monthKeyFormat.format(Date(photo.dateTakenEpochMs))
                    }
                    .map { (key, groupPhotos) ->
                        val sampleDate = Date(groupPhotos.first().dateTakenEpochMs)
                        val title = monthDisplayFormat.format(sampleDate)
                        MonthlyPhotoGroup(
                            yearMonthKey = key,
                            title = title,
                            photoCount = groupPhotos.size,
                            totalSizeBytes = groupPhotos.sumOf { it.sizeBytes },
                            previewPhotos = groupPhotos.take(4)
                        )
                    }
                    .sortedByDescending { it.yearMonthKey }

                // 3. 앨범 (기본 사진첩: Camera, Screenshots, DCIM, Pictures 등) vs 기타 폴더 (사용자 생성: 1, 2, 3...)
                val system = folders.filter { isSystemAlbum(it) }
                val custom = folders.filter { !isSystemAlbum(it) }

                setState {
                    copy(
                        totalActivePhotosCount = photos.size,
                        totalActivePhotosSizeBytes = totalBytes,
                        recentPhotos = recent,
                        monthlyGroups = monthly,
                        systemAlbums = system,
                        customFolders = custom,
                        isLoading = false,
                        isRefreshing = false
                    )
                }
            }
        }
    }

    private fun isSystemAlbum(folder: Folder): Boolean {
        val name = folder.name.lowercase()
        val path = folder.relativePath.lowercase()
        return name in listOf("camera", "dcim", "pictures", "screenshots", "screenshot", "스크린샷", "download", "다운로드") ||
                path.contains("dcim/camera") || path.contains("screenshots") || path.endsWith("pictures")
    }

    override fun onEvent(event: CleanupHubUiEvent) {
        when (event) {
            is CleanupHubUiEvent.SelectTab -> {
                setState { copy(selectedTab = event.tab) }
            }

            is CleanupHubUiEvent.Refresh -> {
                viewModelScope.launch {
                    setState { copy(isRefreshing = true) }
                    photoRepository.syncMediaStore()
                    setState { copy(isRefreshing = false) }
                    emitSideEffect(CleanupHubUiSideEffect.ShowToast("사진 목록이 갱신되었습니다."))
                }
            }

            is CleanupHubUiEvent.StartRecentCleanup -> {
                if (uiState.value.recentPhotos.isEmpty()) {
                    emitSideEffect(CleanupHubUiSideEffect.ShowToast("정리할 최근 사진이 없습니다."))
                } else {
                    emitSideEffect(CleanupHubUiSideEffect.NavigateToRecentCleanup)
                }
            }

            is CleanupHubUiEvent.StartMonthlyCleanup -> {
                val group = uiState.value.monthlyGroups.firstOrNull { it.yearMonthKey == event.yearMonthKey }
                if (group == null || group.photoCount == 0) {
                    emitSideEffect(CleanupHubUiSideEffect.ShowToast("해당 월에 정리할 사진이 없습니다."))
                } else {
                    emitSideEffect(CleanupHubUiSideEffect.NavigateToMonthCleanup(event.yearMonthKey, event.title))
                }
            }

            is CleanupHubUiEvent.StartFolderCleanup -> {
                emitSideEffect(CleanupHubUiSideEffect.NavigateToFolderCleanup(event.bucketId, event.folderName))
            }

            is CleanupHubUiEvent.DeleteFolder -> {
                viewModelScope.launch {
                    val result = photoRepository.deleteFolder(event.bucketId)
                    if (result is com.pocketshrink.app.core.common.result.AppResult.Success) {
                        val backedUpArchives = result.data
                        if (backedUpArchives.isNotEmpty()) {
                            val msg = "폴더 내 ${backedUpArchives.joinToString(", ")} 이 자동으로 백업 되었습니다. 여전히 pocketshrink는 소중한 사진을 간직하고 있어요."
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast(msg))
                        } else {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("'${event.folderName}' 폴더가 완전히 삭제되었습니다."))
                        }
                    }
                }
            }

            is CleanupHubUiEvent.OpenFolderDetail -> {
                emitSideEffect(CleanupHubUiSideEffect.NavigateToFolderDetail(event.bucketId, event.folderName))
            }
        }
    }
}
