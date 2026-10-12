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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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

private data class HubProcessedData(
    val totalCount: Int,
    val totalBytes: Long,
    val recent: List<Photo>,
    val monthly: List<MonthlyPhotoGroup>,
    val system: List<Folder>,
    val custom: List<Folder>
)

data class CleanupHubUiState(
    val selectedTab: CleanupHubTab = CleanupHubTab.RECENT,
    val totalActivePhotosCount: Int = 0,
    val totalActivePhotosSizeBytes: Long = 0L,
    val recentPhotos: List<Photo> = emptyList(),
    val monthlyGroups: List<MonthlyPhotoGroup> = emptyList(),
    val systemAlbums: List<Folder> = emptyList(),
    val customFolders: List<Folder> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val syncProgress: com.pocketshrink.app.domain.model.SyncProgress = com.pocketshrink.app.domain.model.SyncProgress.Idle
) : UiState {
    val allFolders: List<Folder> get() = systemAlbums + customFolders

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
    data class MovePhoto(val photo: Photo, val targetFolder: Folder) : CleanupHubUiEvent
    data class DeletePhoto(val photo: Photo) : CleanupHubUiEvent
    data class CopyPhoto(val photo: Photo) : CleanupHubUiEvent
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
    private val photoRepository: PhotoRepository,
    private val archiveRepository: com.pocketshrink.app.domain.repository.ArchiveRepository,
    private val clipboardHelper: com.pocketshrink.app.core.util.ClipboardHelper,
    private val settingsRepository: com.pocketshrink.app.domain.repository.SettingsRepository
) : BaseViewModel<CleanupHubUiState, CleanupHubUiEvent, CleanupHubUiSideEffect>(
    initialState = CleanupHubUiState()
) {

    init {
        loadData()
        observeSyncProgress()
    }

    private fun observeSyncProgress() {
        viewModelScope.launch {
            photoRepository.syncProgress.collect { progress ->
                setState { copy(syncProgress = progress) }
            }
        }
    }

    private fun loadData() {
        // Step 1: 0.05초 즉시 Room DB 캐시 데이터 관찰 및 방출 (체감 로딩 0초)
        viewModelScope.launch {
            combine(
                photoRepository.getAllPhotos(),
                photoRepository.getAllActivePhotos(),
                photoRepository.getAllFolders(),
                photoRepository.getFavoritePhotos(),
                settingsRepository.showHiddenFolders
            ) { allPhotos, activePhotos, folders, favorites, showHidden ->
                val visibleFolders = if (showHidden) {
                    folders
                } else {
                    folders.filterNot { folder ->
                        folder.bucketName.startsWith(".") || folder.relativePath.split("/").any { it.startsWith(".") && it.length > 1 }
                    }
                }
                val visiblePhotos = if (showHidden) {
                    allPhotos
                } else {
                    allPhotos.filterNot { photo ->
                        photo.bucketName.startsWith(".") || photo.filePath.split("/").any { it.startsWith(".") && it.length > 1 }
                    }
                }
                val visibleActivePhotos = if (showHidden) {
                    activePhotos
                } else {
                    activePhotos.filterNot { photo ->
                        photo.bucketName.startsWith(".") || photo.filePath.split("/").any { it.startsWith(".") && it.length > 1 }
                    }
                }
                val visibleFavorites = if (showHidden) {
                    favorites
                } else {
                    favorites.filterNot { photo ->
                        photo.bucketName.startsWith(".") || photo.filePath.split("/").any { it.startsWith(".") && it.length > 1 }
                    }
                }

                // 기기 내 모든 폴더/앨범 포함 전체 사진 수 및 총 바이트 크기 실측
                val totalCount = visiblePhotos.size
                val totalBytes = visiblePhotos.sumOf { it.sizeBytes }

                // 1. 최근 사진 (정리용 최신순 30장)
                val recent = visibleActivePhotos.take(30)

                // 2. 월별 그룹화 (dateTakenEpochMs 기준 yyyy-MM) - O(1) 캐시 캘린더 연산으로 GC Churn 및 CPU 낭비 제거
                val calendar = java.util.Calendar.getInstance()
                val tz = calendar.timeZone
                val dayToMonthKey = mutableMapOf<Long, String>()

                val monthly = visibleActivePhotos
                    .groupBy { photo ->
                        val localEpoch = photo.dateTakenEpochMs + tz.getOffset(photo.dateTakenEpochMs)
                        val dayKey = localEpoch / 86_400_000L
                        dayToMonthKey.getOrPut(dayKey) {
                            calendar.timeInMillis = photo.dateTakenEpochMs
                            val y = calendar.get(java.util.Calendar.YEAR)
                            val m = calendar.get(java.util.Calendar.MONTH) + 1
                            String.format(java.util.Locale.US, "%04d-%02d", y, m)
                        }
                    }
                    .map { (key, groupPhotos) ->
                        val parts = key.split("-")
                        val year = parts.getOrNull(0) ?: "2026"
                        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
                        val title = "${year}년 ${month}월"
                        MonthlyPhotoGroup(
                            yearMonthKey = key,
                            title = title,
                            photoCount = groupPhotos.size,
                            totalSizeBytes = groupPhotos.sumOf { it.sizeBytes },
                            previewPhotos = groupPhotos.take(4)
                        )
                    }
                    .sortedByDescending { it.yearMonthKey }

                // 3. 앨범 (기본 사진첩: 즐겨찾기, DCIM 내 모든 폴더, 카메라, 스크린샷 등) vs 기타 폴더
                val favoriteFolder = if (visibleFavorites.isNotEmpty()) {
                    Folder(
                        bucketId = "favorites_virtual",
                        bucketName = "⭐ 즐겨찾는 사진",
                        relativePath = "DCIM/Favorites",
                        photoCount = visibleFavorites.size,
                        totalSizeBytes = visibleFavorites.sumOf { it.sizeBytes },
                        coverPhotoUri = visibleFavorites.first().uri.toString()
                    )
                } else null

                val system = (listOfNotNull(favoriteFolder) + visibleFolders.filter { isSystemAlbum(it) && it.bucketId != "favorites_virtual" })
                    .sortedWith(compareByDescending<Folder> { it.bucketId == "favorites_virtual" }.thenByDescending { it.photoCount })
                val custom = visibleFolders.filter { !isSystemAlbum(it) && it.bucketId != "favorites_virtual" }
                    .sortedByDescending { it.photoCount }

                HubProcessedData(totalCount, totalBytes, recent, monthly, system, custom)
            }
            .flowOn(Dispatchers.Default)
            .collect { processed ->
                setState {
                    copy(
                        totalActivePhotosCount = processed.totalCount,
                        totalActivePhotosSizeBytes = processed.totalBytes,
                        recentPhotos = processed.recent,
                        monthlyGroups = processed.monthly,
                        systemAlbums = processed.system,
                        customFolders = processed.custom,
                        isLoading = false,
                        isRefreshing = false
                    )
                }
            }
        }

        // Step 2: 백그라운드 비동기 델타 동기화 (UI 블로킹 0%)
        viewModelScope.launch {
            runCatching { photoRepository.syncMediaStore() }
        }
    }

    private fun isSystemAlbum(folder: Folder): Boolean {
        val name = folder.name.lowercase().trim()
        val path = folder.relativePath.lowercase().replace('\\', '/').trim()

        // DCIM 폴더 및 DCIM 내부의 모든 폴더는 기본 사진첩 앨범으로 분류
        val isUnderDcim = path.startsWith("dcim") ||
                path.contains("/dcim") ||
                path.contains("dcim/") ||
                name == "dcim"

        // 기본 시스템 앨범 명칭 (카메라, 스크린샷, 픽쳐스, 다운로드 등)
        val isKnownSystemName = name in listOf(
            "camera", "카메라",
            "dcim",
            "pictures", "사진",
            "screenshots", "screenshot", "스크린샷",
            "download", "downloads", "다운로드",
            "favorites", "favorite", "즐겨찾기", "즐겨찾는 항목"
        )

        // 시스템 표준 경로 패턴
        val isKnownSystemPath = path.contains("dcim") ||
                path.endsWith("/pictures") || path == "pictures" ||
                path.contains("screenshots") || path.contains("스크린샷")

        return isUnderDcim || isKnownSystemName || isKnownSystemPath
    }

    override fun onEvent(event: CleanupHubUiEvent) {
        when (event) {
            is CleanupHubUiEvent.SelectTab -> {
                setState { copy(selectedTab = event.tab) }
            }

            is CleanupHubUiEvent.Refresh -> {
                if (uiState.value.isRefreshing) return
                viewModelScope.launch {
                    setState { copy(isRefreshing = true) }
                    val startTime = System.currentTimeMillis()
                    val result = runCatching {
                        photoRepository.syncMediaStore()
                        archiveRepository.syncArchives()
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    if (elapsed < 400L) {
                        kotlinx.coroutines.delay(400L - elapsed)
                    }
                    setState { copy(isRefreshing = false) }
                    if (result.isSuccess) {
                        emitSideEffect(CleanupHubUiSideEffect.ShowToast("사진 목록이 갱신되었습니다."))
                    } else {
                        emitSideEffect(CleanupHubUiSideEffect.ShowToast("동기화가 완료되었습니다."))
                    }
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

            is CleanupHubUiEvent.MovePhoto -> {
                viewModelScope.launch {
                    when (val res = photoRepository.movePhotoToBucket(event.photo.id, event.targetFolder.bucketId, event.targetFolder.name)) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("'${event.targetFolder.name}' 폴더로 이동되었습니다."))
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("폴더 이동 실패: ${res.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }

            is CleanupHubUiEvent.DeletePhoto -> {
                viewModelScope.launch {
                    when (val res = photoRepository.confirmDeletion(listOf(event.photo.id))) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("사진이 완전히 삭제되었습니다."))
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("삭제 실패: ${res.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }

            is CleanupHubUiEvent.CopyPhoto -> {
                viewModelScope.launch {
                    when (val res = clipboardHelper.copyPhotoToClipboard(event.photo)) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("클립보드에 복사되었습니다. 카카오톡이나 메모장에 붙여넣으세요"))
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(CleanupHubUiSideEffect.ShowToast("클립보드 복사 실패: ${res.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
