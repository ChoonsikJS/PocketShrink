package com.pocketshrink.app.feature.folder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.ArchiveRepository
import com.pocketshrink.app.domain.repository.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FolderDetailUiState(
    val bucketId: String = "",
    val folderName: String = "",
    val photos: List<Photo> = emptyList(),
    val archives: List<Archive> = emptyList(),
    val folders: List<com.pocketshrink.app.domain.model.Folder> = emptyList(),
    val selectedPhotoIds: Set<Long> = emptySet(),
    val isSelectionModeActive: Boolean = false,
    val isZipSheetOpen: Boolean = false,
    val isLoading: Boolean = false,
    val isCleanupDialogOpen: Boolean = false,
    val pendingCleanupArchiveId: String? = null
) : UiState {
    val isSelectionMode: Boolean get() = isSelectionModeActive || selectedPhotoIds.isNotEmpty()
    val selectedPhotos: List<Photo> get() = photos.filter { it.id in selectedPhotoIds }
}

sealed interface FolderDetailUiEvent : UiEvent {
    data class TogglePhotoSelection(val photoId: Long) : FolderDetailUiEvent
    data object ToggleSelectionMode : FolderDetailUiEvent
    data object SelectAllPhotos : FolderDetailUiEvent
    data object ClearSelection : FolderDetailUiEvent
    data object DeleteSelectedPhotos : FolderDetailUiEvent
    data object OpenZipSheet : FolderDetailUiEvent
    data object DismissZipSheet : FolderDetailUiEvent
    data class ClickArchive(val archiveId: String) : FolderDetailUiEvent
    data class ConfirmArchive(
        val preset: com.pocketshrink.app.feature.archive.CompressionPreset,
        val archiveName: String,
        val deleteOriginal: Boolean,
        val mergeArchiveId: String? = null
    ) : FolderDetailUiEvent
    data class MovePhoto(val photo: Photo, val targetFolder: com.pocketshrink.app.domain.model.Folder) : FolderDetailUiEvent
    data class DeletePhoto(val photo: Photo) : FolderDetailUiEvent
    data class CopyPhoto(val photo: Photo) : FolderDetailUiEvent
    data object NavigateBack : FolderDetailUiEvent
    data object MinimizeArchiveProgress : FolderDetailUiEvent
    data object ExpandArchiveProgress : FolderDetailUiEvent
    data class ConfirmFolderCleanup(val archiveId: String) : FolderDetailUiEvent
    data object DismissFolderCleanup : FolderDetailUiEvent
}

sealed interface FolderDetailUiSideEffect : UiSideEffect {
    data object NavigateBack : FolderDetailUiSideEffect
    data class NavigateToArchive(val archiveId: String) : FolderDetailUiSideEffect
    data class ShowToast(val message: String) : FolderDetailUiSideEffect
}

@HiltViewModel
class FolderDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val photoRepository: PhotoRepository,
    private val archiveRepository: ArchiveRepository,
    private val clipboardHelper: com.pocketshrink.app.core.util.ClipboardHelper,
    val archiveProgressManager: com.pocketshrink.app.core.archive.ArchiveProgressManager,
    @com.pocketshrink.app.di.ApplicationScope private val appScope: kotlinx.coroutines.CoroutineScope
) : BaseViewModel<FolderDetailUiState, FolderDetailUiEvent, FolderDetailUiSideEffect>(
    initialState = run {
        val rawBucketId = savedStateHandle.get<String>("bucketId") ?: ""
        val rawFolderName = savedStateHandle.get<String>("folderName") ?: "폴더"
        val bucketId = runCatching { java.net.URLDecoder.decode(rawBucketId, "UTF-8") }.getOrDefault(rawBucketId)
        val folderName = runCatching { java.net.URLDecoder.decode(rawFolderName, "UTF-8") }.getOrDefault(rawFolderName)
        FolderDetailUiState(
            bucketId = bucketId,
            folderName = folderName,
            isLoading = true
        )
    }
) {

    init {
        loadFolderData()
    }

    private fun loadFolderData() {
        val bucketId = uiState.value.bucketId
        val folderName = uiState.value.folderName
        if (bucketId.isBlank() && folderName.isBlank()) return

        viewModelScope.launch {
            combine(
                photoRepository.getPhotosByBucket(bucketId, folderName),
                archiveRepository.getArchivesByFolder(bucketId, folderName),
                photoRepository.getAllFolders()
            ) { photos, archives, folders ->
                Triple(photos, archives, folders)
            }.collect { (photos, archives, folders) ->
                setState {
                    copy(
                        photos = photos,
                        archives = archives,
                        folders = folders,
                        isLoading = false
                    )
                }
            }
        }

        // 백그라운드에서 해당 폴더의 물리 사진 파일, 기존 ZIP 아카이브 및 DB 색인 자동 동기화
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                photoRepository.syncFolderPhotos(bucketId, folderName)
            }
            runCatching {
                archiveRepository.syncArchives()
            }
        }
    }

    override fun onEvent(event: FolderDetailUiEvent) {
        when (event) {
            is FolderDetailUiEvent.TogglePhotoSelection -> {
                val current = uiState.value.selectedPhotoIds
                val updated = if (event.photoId in current) current - event.photoId else current + event.photoId
                setState { copy(selectedPhotoIds = updated, isSelectionModeActive = updated.isNotEmpty()) }
            }

            is FolderDetailUiEvent.ToggleSelectionMode -> {
                val newActive = !uiState.value.isSelectionModeActive
                setState {
                    copy(
                        isSelectionModeActive = newActive,
                        selectedPhotoIds = if (!newActive) emptySet() else selectedPhotoIds
                    )
                }
            }

            is FolderDetailUiEvent.SelectAllPhotos -> {
                val allIds = uiState.value.photos.map { it.id }.toSet()
                setState { copy(selectedPhotoIds = allIds, isSelectionModeActive = true) }
            }

            is FolderDetailUiEvent.ClearSelection -> {
                setState { copy(selectedPhotoIds = emptySet(), isSelectionModeActive = false) }
            }

            is FolderDetailUiEvent.DeleteSelectedPhotos -> {
                val selectedIds = uiState.value.selectedPhotoIds.toList()
                if (selectedIds.isEmpty()) return
                viewModelScope.launch {
                    photoRepository.confirmDeletion(selectedIds)
                    emitSideEffect(FolderDetailUiSideEffect.ShowToast("${selectedIds.size}장의 사진이 삭제되었습니다."))
                    setState { copy(selectedPhotoIds = emptySet(), isSelectionModeActive = false) }
                }
            }

            is FolderDetailUiEvent.OpenZipSheet -> {
                if (uiState.value.selectedPhotoIds.isNotEmpty()) {
                    setState { copy(isZipSheetOpen = true) }
                } else {
                    emitSideEffect(FolderDetailUiSideEffect.ShowToast("압축할 사진을 먼저 선택해 주세요."))
                }
            }

            is FolderDetailUiEvent.DismissZipSheet -> {
                setState { copy(isZipSheetOpen = false) }
            }

            is FolderDetailUiEvent.ClickArchive -> {
                emitSideEffect(FolderDetailUiSideEffect.NavigateToArchive(event.archiveId))
            }

            is FolderDetailUiEvent.ConfirmArchive -> {
                val selected = uiState.value.selectedPhotos
                val isAllPhotosInFolder = selected.size >= uiState.value.photos.size && uiState.value.photos.isNotEmpty()
                // 압축 착수 즉시 선택 해제하여 하단 미니 바 겹침 및 중복 조작 방지
                setState {
                    copy(
                        isZipSheetOpen = false,
                        selectedPhotoIds = emptySet(),
                        isSelectionModeActive = false
                    )
                }
                appScope.launch {
                    val isSmart = event.preset == com.pocketshrink.app.feature.archive.CompressionPreset.SMART_LIGHTWEIGHT
                    val level = if (isSmart) 9 else 5
                    val result = if (event.mergeArchiveId != null) {
                        archiveRepository.mergePhotosToArchive(
                            archiveId = event.mergeArchiveId,
                            targetPhotos = selected,
                            compressionLevel = level,
                            isSmartCompression = isSmart,
                            onProgress = { _, _ -> }
                        )
                    } else {
                        archiveRepository.compressFolderPhotos(
                            bucketId = uiState.value.bucketId,
                            targetPhotos = selected,
                            compressionLevel = level,
                            isSmartCompression = isSmart,
                            customArchiveName = event.archiveName
                        ) { _, _ -> }
                    }
                    when (result) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            var deletionSucceeded = true
                            if (event.deleteOriginal) {
                                val deleteResult = photoRepository.confirmDeletion(selected.map { it.id })
                                if (deleteResult !is com.pocketshrink.app.core.common.result.AppResult.Success) {
                                    deletionSucceeded = false
                                }
                            }
                            val msg = if (event.mergeArchiveId != null) "기존 아카이브에 병합 완료" else "ZIP 아카이브 생성 완료"
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast(msg))
                            if (event.deleteOriginal && deletionSucceeded && isAllPhotosInFolder && event.mergeArchiveId == null) {
                                setState {
                                    copy(
                                        isCleanupDialogOpen = true,
                                        pendingCleanupArchiveId = result.data.archiveId
                                    )
                                }
                            }
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("압축 실패: ${result.exception.message}"))
                        }
                        else -> {}
                    }
                }
            }

            is FolderDetailUiEvent.MinimizeArchiveProgress -> {
                archiveProgressManager.setMinimized(true)
            }

            is FolderDetailUiEvent.ExpandArchiveProgress -> {
                archiveProgressManager.setMinimized(false)
            }

            is FolderDetailUiEvent.ConfirmFolderCleanup -> {
                setState { copy(isCleanupDialogOpen = false) }
                viewModelScope.launch {
                    when (val moveResult = archiveRepository.moveArchiveToDedicatedFolder(event.archiveId)) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            photoRepository.cleanupEmptyFolder(uiState.value.bucketId, uiState.value.folderName)
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("'${uiState.value.folderName}' 폴더를 정리하고 ZIP을 팟샤 보관함으로 이동했습니다."))
                            emitSideEffect(FolderDetailUiSideEffect.NavigateBack)
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("ZIP 이동 실패: ${moveResult.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }

            is FolderDetailUiEvent.DismissFolderCleanup -> {
                setState { copy(isCleanupDialogOpen = false, pendingCleanupArchiveId = null) }
            }

            is FolderDetailUiEvent.NavigateBack -> {
                emitSideEffect(FolderDetailUiSideEffect.NavigateBack)
            }

            is FolderDetailUiEvent.MovePhoto -> {
                viewModelScope.launch {
                    when (val res = photoRepository.movePhotoToBucket(event.photo.id, event.targetFolder.bucketId, event.targetFolder.name)) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("'${event.targetFolder.name}' 폴더로 이동되었습니다."))
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("폴더 이동 실패: ${res.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }

            is FolderDetailUiEvent.DeletePhoto -> {
                viewModelScope.launch {
                    when (val res = photoRepository.confirmDeletion(listOf(event.photo.id))) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("사진이 완전히 삭제되었습니다."))
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("삭제 실패: ${res.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }

            is FolderDetailUiEvent.CopyPhoto -> {
                viewModelScope.launch {
                    when (val res = clipboardHelper.copyPhotoToClipboard(event.photo)) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("클립보드에 복사되었습니다. 카카오톡이나 메모장에 붙여넣으세요"))
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(FolderDetailUiSideEffect.ShowToast("클립보드 복사 실패: ${res.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
