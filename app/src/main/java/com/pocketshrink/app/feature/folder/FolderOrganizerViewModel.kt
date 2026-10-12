package com.pocketshrink.app.feature.folder

import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.FolderCategoryTag
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.ArchiveRepository
import com.pocketshrink.app.domain.repository.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.repository.SettingsRepository
import javax.inject.Inject

@HiltViewModel
class FolderOrganizerViewModel @Inject constructor(
    private val photoRepository: PhotoRepository,
    private val archiveRepository: ArchiveRepository,
    private val settingsRepository: SettingsRepository,
    val archiveProgressManager: com.pocketshrink.app.core.archive.ArchiveProgressManager,
    @com.pocketshrink.app.di.ApplicationScope private val appScope: kotlinx.coroutines.CoroutineScope
) : BaseViewModel<FolderOrganizerUiState, FolderOrganizerUiEvent, FolderOrganizerUiSideEffect>(
    initialState = FolderOrganizerUiState(isLoading = true)
) {

    init {
        loadData()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { photoRepository.syncMediaStore() }
            runCatching { archiveRepository.syncArchives() }
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            combine(
                photoRepository.getAllFolders(),
                archiveRepository.getAllArchives(),
                photoRepository.getKeptPhotos(),
                settingsRepository.showHiddenFolders
            ) { folders, archives, keptPhotos, showHidden ->
                val visibleFolders = (if (showHidden) {
                    folders
                } else {
                    folders.filterNot { folder ->
                        folder.bucketName.startsWith(".") || folder.relativePath.split("/").any { it.startsWith(".") && it.length > 1 }
                    }
                }).sortedByDescending { it.photoCount }
                Triple(visibleFolders, archives, keptPhotos)
            }
            .flowOn(Dispatchers.Default)
            .collect { (folders, archives, keptPhotos) ->
                setState {
                    copy(
                        folders = folders,
                        archives = archives,
                        keptPhotos = keptPhotos,
                        isLoading = false
                    )
                }
            }
        }
    }

    override fun onEvent(event: FolderOrganizerUiEvent) {
        when (event) {
            is FolderOrganizerUiEvent.Refresh -> {
                if (uiState.value.isRefreshing) return
                viewModelScope.launch {
                    setState { copy(isRefreshing = true) }
                    val startTime = System.currentTimeMillis()
                    runCatching { photoRepository.syncMediaStore() }
                    runCatching { archiveRepository.syncArchives() }
                    val elapsed = System.currentTimeMillis() - startTime
                    if (elapsed < 400L) {
                        kotlinx.coroutines.delay(400L - elapsed)
                    }
                    setState { copy(isRefreshing = false) }
                    emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("앨범 목록이 동기화되었습니다."))
                }
            }

            is FolderOrganizerUiEvent.SelectCategory -> {
                setState { copy(selectedCategory = event.category) }
            }

            is FolderOrganizerUiEvent.UpdateSearchQuery -> {
                setState { copy(searchQuery = event.query) }
            }

            is FolderOrganizerUiEvent.ClickFolder -> {
                emitSideEffect(FolderOrganizerUiSideEffect.NavigateToFolderDetail(event.folder.bucketId, event.folder.bucketName))
            }

            is FolderOrganizerUiEvent.ClickArchive -> {
                emitSideEffect(FolderOrganizerUiSideEffect.NavigateToArchiveViewer(event.archive.archiveId))
            }

            is FolderOrganizerUiEvent.OpenCreateFolderDialog -> {
                setState { copy(isCreateFolderDialogOpen = true) }
            }

            is FolderOrganizerUiEvent.DismissCreateFolderDialog -> {
                setState { copy(isCreateFolderDialogOpen = false) }
            }

            is FolderOrganizerUiEvent.CreateFolder -> {
                setState { copy(isCreateFolderDialogOpen = false) }
                viewModelScope.launch {
                    val result = photoRepository.createFolder(event.name, event.tag)
                    if (result is com.pocketshrink.app.core.common.result.AppResult.Success) {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("폴더 [${event.name}] 생성 완료"))
                    } else {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("폴더 생성 실패"))
                    }
                }
            }

            is FolderOrganizerUiEvent.PhotoDropToFolder -> {
                val targetFolder = uiState.value.folders.firstOrNull { it.bucketId == event.targetBucketId }
                val updatedFolders = uiState.value.folders.map { folder ->
                    if (folder.bucketId == event.targetBucketId) {
                        folder.copy(photoCount = folder.photoCount + event.photoCount)
                    } else folder
                }
                setState { copy(folders = updatedFolders, hoveredFolderBucketId = null) }
                if (event.photoIds.isNotEmpty() && targetFolder != null) {
                    viewModelScope.launch {
                        event.photoIds.forEach { photoId ->
                            photoRepository.movePhotoToBucket(photoId, targetFolder.bucketId, targetFolder.name)
                        }
                        photoRepository.syncMediaStore()
                    }
                }
                emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("${event.photoCount}장의 사진이 이동되었습니다."))
            }

            is FolderOrganizerUiEvent.SwipeCleanupFolder -> {
                emitSideEffect(FolderOrganizerUiSideEffect.NavigateToFolderSwipe(event.folder.bucketId, event.folder.bucketName))
            }

            is FolderOrganizerUiEvent.DeleteFolder -> {
                viewModelScope.launch {
                    val result = photoRepository.deleteFolder(event.bucketId)
                    if (result is com.pocketshrink.app.core.common.result.AppResult.Success) {
                        val backedUpArchives = result.data
                        if (backedUpArchives.isNotEmpty()) {
                            val msg = "폴더 내 ${backedUpArchives.joinToString(", ")} 이 자동으로 백업 되었습니다. 여전히 pocketshrink는 소중한 사진을 간직하고 있어요."
                            emitSideEffect(FolderOrganizerUiSideEffect.ShowBackupNotification(msg))
                        } else {
                            emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("'${event.folderName}' 폴더가 완전히 삭제되었습니다."))
                        }
                    } else {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("폴더 삭제 실패"))
                    }
                }
            }

            is FolderOrganizerUiEvent.OpenArchiveList -> {
                emitSideEffect(FolderOrganizerUiSideEffect.NavigateToArchiveList)
            }

            is FolderOrganizerUiEvent.MoveFolderSubfolder -> {
                viewModelScope.launch {
                    val result = photoRepository.moveFolderAsSubfolder(event.sourceBucketId, event.targetBucketId)
                    if (result is com.pocketshrink.app.core.common.result.AppResult.Success) {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("폴더를 대상 폴더 안으로 이동했습니다."))
                    } else {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("폴더 이동 실패"))
                    }
                }
            }

            is FolderOrganizerUiEvent.MergeFolderPhotos -> {
                viewModelScope.launch {
                    val result = photoRepository.mergeFolderPhotos(event.sourceBucketId, event.targetBucketId)
                    if (result is com.pocketshrink.app.core.common.result.AppResult.Success) {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("사진을 모두 이동하고 이전 폴더를 삭제했습니다."))
                    } else {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("사진 이동 실패"))
                    }
                }
            }

            is FolderOrganizerUiEvent.CompressFolder -> {
                viewModelScope.launch {
                    val photos = photoRepository.getPhotosByBucket(event.folder.bucketId, event.folder.bucketName).firstOrNull() ?: emptyList()
                    if (photos.isEmpty()) {
                        emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("압축할 사진이 없습니다."))
                    } else {
                        setState { copy(activeCompressPhotos = photos, activeCompressFolder = event.folder) }
                    }
                }
            }

            is FolderOrganizerUiEvent.DismissCompressFolder -> {
                setState { copy(activeCompressPhotos = null, activeCompressFolder = null) }
            }

            is FolderOrganizerUiEvent.ConfirmArchiveFolder -> {
                val folder = uiState.value.activeCompressFolder ?: return
                val photos = uiState.value.activeCompressPhotos ?: return
                val isAllPhotosInFolder = photos.size >= folder.photoCount
                setState { copy(activeCompressPhotos = null, activeCompressFolder = null) }
                appScope.launch {
                    val isSmart = event.preset == com.pocketshrink.app.feature.archive.CompressionPreset.SMART_LIGHTWEIGHT
                    val level = if (isSmart) 9 else 5
                    val result = if (event.mergeArchiveId != null) {
                        archiveRepository.mergePhotosToArchive(
                            archiveId = event.mergeArchiveId,
                            targetPhotos = photos,
                            compressionLevel = level,
                            isSmartCompression = isSmart
                        ) { _, _ -> }
                    } else {
                        archiveRepository.compressFolderPhotos(
                            bucketId = folder.bucketId,
                            targetPhotos = photos,
                            compressionLevel = level,
                            isSmartCompression = isSmart,
                            customArchiveName = event.archiveName
                        ) { _, _ -> }
                    }
                    when (result) {
                        is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                            if (event.deleteOriginal) {
                                photoRepository.confirmDeletion(photos.map { it.id })
                            }
                            val msg = if (event.mergeArchiveId != null) "기존 ZIP에 병합 완료" else "ZIP 아카이브 생성 완료"
                            emitSideEffect(FolderOrganizerUiSideEffect.ShowToast(msg))
                            if (event.deleteOriginal && isAllPhotosInFolder && event.mergeArchiveId == null) {
                                setState {
                                    copy(
                                        isCleanupDialogOpen = true,
                                        pendingCleanupArchiveId = result.data.archiveId,
                                        pendingCleanupFolder = folder
                                    )
                                }
                            }
                        }
                        is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                            emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("압축 실패: ${result.exception.message}"))
                        }
                        else -> {}
                    }
                }
            }

            is FolderOrganizerUiEvent.MinimizeArchiveProgress -> {
                archiveProgressManager.setMinimized(true)
            }

            is FolderOrganizerUiEvent.ExpandArchiveProgress -> {
                archiveProgressManager.setMinimized(false)
            }

            is FolderOrganizerUiEvent.ConfirmFolderCleanup -> {
                setState { copy(isCleanupDialogOpen = false, pendingCleanupArchiveId = null, pendingCleanupFolder = null) }
                viewModelScope.launch {
                    when (val moveResult = archiveRepository.moveArchiveToDedicatedFolder(event.archiveId)) {
                        is AppResult.Success -> {
                            photoRepository.cleanupEmptyFolder(event.bucketId, event.folderName)
                            emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("'${event.folderName}' 폴더를 정리하고 ZIP을 팟샤 보관함으로 이동했습니다."))
                        }
                        is AppResult.Error -> {
                            emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("ZIP 이동 실패: ${moveResult.exception.message}"))
                        }
                        else -> Unit
                    }
                }
            }

            is FolderOrganizerUiEvent.DismissFolderCleanup -> {
                setState { copy(isCleanupDialogOpen = false, pendingCleanupArchiveId = null, pendingCleanupFolder = null) }
            }
        }
    }

    fun restoreArchive(archive: Archive, customTargetName: String? = null) {
        viewModelScope.launch {
            setState { copy(isLoading = true) }
            val targetFolder = customTargetName?.takeIf { it.isNotBlank() } ?: archive.bucketName.ifBlank { "Restored" }
            val result = archiveRepository.restoreArchivePhotos(
                archiveId = archive.archiveId,
                entryNames = emptyList(),
                targetBucketName = targetFolder
            )
            setState { copy(isLoading = false) }
            when (result) {
                is com.pocketshrink.app.core.common.result.AppResult.Success -> {
                    emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("'${archive.archiveName}.zip' 사진이 [$targetFolder] 폴더로 복원되었습니다."))
                    photoRepository.syncMediaStore()
                }
                is com.pocketshrink.app.core.common.result.AppResult.Error -> {
                    emitSideEffect(FolderOrganizerUiSideEffect.ShowToast("복원 실패: ${result.exception.message}"))
                }
                else -> Unit
            }
        }
    }
}
