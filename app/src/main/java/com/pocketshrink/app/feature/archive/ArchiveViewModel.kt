package com.pocketshrink.app.feature.archive

import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.data.mediastore.MediaStoreScanner
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.ArchiveRepository
import com.pocketshrink.app.domain.usecase.CompressFolderPhotosUseCase
import com.pocketshrink.app.domain.usecase.RestoreArchivePhotoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ArchiveViewModel @Inject constructor(
    private val archiveRepository: ArchiveRepository,
    private val compressFolderPhotosUseCase: CompressFolderPhotosUseCase,
    private val restoreArchivePhotoUseCase: RestoreArchivePhotoUseCase,
    private val mediaStoreScanner: MediaStoreScanner
) : BaseViewModel<ArchiveUiState, ArchiveEvent, ArchiveSideEffect>(ArchiveUiState()) {

    init {
        observeArchives()
        observeSavedBytes()
        syncArchives()
    }

    override fun onEvent(event: ArchiveEvent) {
        when (event) {
            is ArchiveEvent.LoadArchives, ArchiveEvent.Refresh -> {
                observeArchives()
                syncArchives()
            }
            is ArchiveEvent.SelectArchive -> handleSelectArchive(event.archive)
            is ArchiveEvent.ToggleItemSelection -> handleToggleItemSelection(event.entryName)
            is ArchiveEvent.SelectAllItems -> handleSelectAllItems()
            is ArchiveEvent.ClearItemSelection -> handleClearSelection()
            is ArchiveEvent.CompressFolder -> handleCompressFolder(
                bucketId = event.bucketId,
                photos = event.photos,
                level = event.compressionLevel
            )
            is ArchiveEvent.RestoreSelected -> handleRestoreSelected(event.targetBucketName)
            is ArchiveEvent.DeleteArchive -> handleDeleteArchive(event.archiveId)
        }
    }

    private fun syncArchives() {
        viewModelScope.launch {
            archiveRepository.syncArchives()
        }
    }

    private fun observeArchives() {
        archiveRepository.getAllArchives()
            .onEach { archives ->
                setState { copy(archives = archives, isLoading = false) }
            }
            .launchIn(viewModelScope)
    }

    private fun observeSavedBytes() {
        archiveRepository.getTotalSavedBytes()
            .onEach { savedBytes ->
                setState { copy(totalSavedBytes = savedBytes) }
            }
            .launchIn(viewModelScope)
    }

    private fun handleSelectArchive(archive: Archive) {
        setState {
            copy(
                selectedArchive = archive,
                selectedItemNames = emptySet(),
                isLoading = true
            )
        }
        archiveRepository.getArchiveItems(archive.archiveId)
            .onEach { items ->
                setState { copy(archiveItems = items, isLoading = false) }
            }
            .launchIn(viewModelScope)

        emitSideEffect(ArchiveSideEffect.NavigateToArchiveViewer(archive.archiveId))
    }

    private fun handleToggleItemSelection(entryName: String) {
        val currentSet = uiState.value.selectedItemNames
        val newSet = if (currentSet.contains(entryName)) {
            currentSet - entryName
        } else {
            currentSet + entryName
        }
        setState { copy(selectedItemNames = newSet) }
    }

    private fun handleSelectAllItems() {
        val allNames = uiState.value.archiveItems.map { it.entryName }.toSet()
        setState { copy(selectedItemNames = allNames) }
    }

    private fun handleClearSelection() {
        setState { copy(selectedItemNames = emptySet()) }
    }

    private fun handleCompressFolder(
        bucketId: String,
        photos: List<Photo>,
        level: Int
    ) {
        viewModelScope.launch {
            setState {
                copy(
                    isCompressing = true,
                    compressionProgress = 0f,
                    currentCompressingFileName = ""
                )
            }

            val result = compressFolderPhotosUseCase(
                bucketId = bucketId,
                photos = photos,
                compressionLevel = level,
                onProgress = { progress, fileName ->
                    setState {
                        copy(
                            compressionProgress = progress,
                            currentCompressingFileName = fileName
                        )
                    }
                }
            )

            setState { copy(isCompressing = false) }

            when (result) {
                is AppResult.Success -> {
                    val archive = result.data
                    emitSideEffect(ArchiveSideEffect.ShowCompressionCompleteDialog(archive))

                    // 원본 사진 안전 삭제를 위한 시스템 휴지통 요청 Intent 생성
                    val uris = photos.map { it.uri }
                    val deleteRequest = mediaStoreScanner.createTrashRequest(uris, isTrash = true)
                    if (deleteRequest != null) {
                        emitSideEffect(ArchiveSideEffect.RequestOriginalDeletion(deleteRequest))
                    } else {
                        emitSideEffect(ArchiveSideEffect.ShowToast("${photos.size}장 압축 완료 (용량 ${archive.formattedSavedSize} 절감)"))
                    }
                }
                is AppResult.Error -> {
                    emitSideEffect(ArchiveSideEffect.ShowToast("압축 실패: ${result.exception.message}"))
                }
                else -> Unit
            }
        }
    }

    private fun handleRestoreSelected(targetBucketName: String) {
        val archive = uiState.value.selectedArchive ?: return
        val selectedEntries = uiState.value.selectedItemNames.toList()
        if (selectedEntries.isEmpty()) {
            emitSideEffect(ArchiveSideEffect.ShowToast("복원할 사진을 선택해주세요."))
            return
        }

        viewModelScope.launch {
            setState { copy(isRestoring = true) }
            val result = restoreArchivePhotoUseCase(
                archiveId = archive.archiveId,
                entryNames = selectedEntries,
                targetBucketName = targetBucketName
            )
            setState { copy(isRestoring = false) }

            when (result) {
                is AppResult.Success -> {
                    emitSideEffect(ArchiveSideEffect.ShowToast("${result.data.size}장의 사진이 갤러리로 복원되었습니다."))
                    handleClearSelection()
                }
                is AppResult.Error -> {
                    emitSideEffect(ArchiveSideEffect.ShowToast("복원 실패: ${result.exception.message}"))
                }
                else -> Unit
            }
        }
    }

    private fun handleDeleteArchive(archiveId: String) {
        viewModelScope.launch {
            when (val result = archiveRepository.deleteArchive(archiveId)) {
                is AppResult.Success -> {
                    emitSideEffect(ArchiveSideEffect.ShowToast("아카이브가 삭제되었습니다."))
                }
                is AppResult.Error -> {
                    emitSideEffect(ArchiveSideEffect.ShowToast("삭제 실패: ${result.exception.message}"))
                }
                else -> Unit
            }
        }
    }
}
