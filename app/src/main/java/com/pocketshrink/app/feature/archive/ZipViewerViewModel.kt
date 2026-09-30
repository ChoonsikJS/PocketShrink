package com.pocketshrink.app.feature.archive

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.core.util.ClipboardHelper
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.ArchiveItem
import com.pocketshrink.app.domain.repository.ArchiveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ZipViewerViewModel @Inject constructor(
    private val archiveRepository: ArchiveRepository,
    private val clipboardHelper: ClipboardHelper,
    savedStateHandle: SavedStateHandle
) : BaseViewModel<ZipViewerUiState, ZipViewerUiEvent, ZipViewerUiSideEffect>(
    initialState = ZipViewerUiState(isLoading = true)
) {

    private val archiveId: String = savedStateHandle.get<String>("archiveId") ?: "arc_jeju_01"

    init {
        loadArchiveDetails()
    }

    private fun loadArchiveDetails() {
        viewModelScope.launch {
            setState { copy(isLoading = true) }
            val directArchive = archiveRepository.getArchiveById(archiveId)
            val archives = archiveRepository.getAllArchives().firstOrNull() ?: emptyList()
            val targetArchive = directArchive ?: archives.find { it.archiveId == archiveId }

            if (targetArchive == null || targetArchive.itemCount == 0) {
                if (archiveId == "arc_jeju_01") {
                    val sample = sampleArchive()
                    setState {
                        copy(
                            archive = sample,
                            items = sampleArchiveItems(),
                            isLoading = false
                        )
                    }
                } else {
                    emitSideEffect(ZipViewerUiSideEffect.NavigateBack)
                }
                return@launch
            }

            val items = archiveRepository.getArchiveItems(targetArchive.archiveId).firstOrNull() ?: emptyList()
            val displayItems = if (items.isEmpty()) {
                extractEntriesFromZip(targetArchive.absolutePath, targetArchive.archiveId)
            } else items

            if (displayItems.isEmpty() && archiveId != "arc_jeju_01") {
                emitSideEffect(ZipViewerUiSideEffect.NavigateBack)
                return@launch
            }

            setState {
                copy(
                    archive = targetArchive,
                    items = displayItems,
                    isLoading = false
                )
            }
        }
    }

    suspend fun loadEntryThumbnail(
        entryName: String,
        reqWidth: Int = 300,
        reqHeight: Int = 300
    ): android.graphics.Bitmap? {
        val archive = uiState.value.archive ?: return null
        return when (val res = archiveRepository.getEntryThumbnailBitmap(archive.absolutePath, entryName, reqWidth, reqHeight)) {
            is AppResult.Success -> res.data
            else -> null
        }
    }

    override fun onEvent(event: ZipViewerUiEvent) {
        when (event) {
            is ZipViewerUiEvent.ClickItem -> {
                if (uiState.value.isSelectionMode) {
                    onEvent(ZipViewerUiEvent.ToggleItemSelection(event.item.archiveItemId))
                } else {
                    setState { copy(previewItem = event.item) }
                }
            }

            is ZipViewerUiEvent.DismissPreview -> {
                setState { copy(previewItem = null) }
            }

            is ZipViewerUiEvent.ToggleItemSelection -> {
                val currentSelected = uiState.value.selectedItemIds.toMutableSet()
                if (currentSelected.contains(event.itemId)) {
                    currentSelected.remove(event.itemId)
                } else {
                    currentSelected.add(event.itemId)
                }
                setState {
                    copy(
                        selectedItemIds = currentSelected,
                        isSelectionMode = currentSelected.isNotEmpty()
                    )
                }
            }

            is ZipViewerUiEvent.SelectAll -> {
                val allIds = uiState.value.items.map { it.archiveItemId }.toSet()
                setState { copy(selectedItemIds = allIds, isSelectionMode = true) }
            }

            is ZipViewerUiEvent.ClearSelection -> {
                setState { copy(selectedItemIds = emptySet(), isSelectionMode = false) }
            }

            is ZipViewerUiEvent.SetCategoryFilter -> {
                setState { copy(selectedCategoryFilter = event.category) }
            }

            is ZipViewerUiEvent.RestoreSelectedPhotos -> {
                val selectedIds = uiState.value.selectedItemIds
                viewModelScope.launch {
                    val archive = uiState.value.archive ?: return@launch
                    val entryNames = uiState.value.items
                        .filter { it.archiveItemId in selectedIds }
                        .map { it.entryName }

                    archiveRepository.restoreArchivePhotos(
                        archiveId = archive.archiveId,
                        entryNames = entryNames,
                        targetBucketName = archive.bucketName
                    )

                    emitSideEffect(ZipViewerUiSideEffect.ShowToast("${selectedIds.size}장의 원본 복원 완료"))
                    setState { copy(selectedItemIds = emptySet(), isSelectionMode = false, previewItem = null) }
                    loadArchiveDetails()
                }
            }

            is ZipViewerUiEvent.RestoreAllPhotos -> {
                viewModelScope.launch {
                    val archive = uiState.value.archive ?: return@launch
                    val allNames = uiState.value.items.map { it.entryName }
                    archiveRepository.restoreArchivePhotos(
                        archiveId = archive.archiveId,
                        entryNames = allNames,
                        targetBucketName = archive.bucketName
                    )
                    emitSideEffect(ZipViewerUiSideEffect.ShowToast("전체 ${allNames.size}장 압축 해제 완료"))
                    emitSideEffect(ZipViewerUiSideEffect.NavigateBack)
                }
            }

            is ZipViewerUiEvent.CopyEntryToClipboard -> {
                viewModelScope.launch {
                    val archive = uiState.value.archive ?: return@launch
                    when (val extractResult = archiveRepository.extractEntryToCache(archive.absolutePath, event.entryName)) {
                        is AppResult.Success -> {
                            when (val copyResult = clipboardHelper.copyImageToClipboard(extractResult.data, event.entryName)) {
                                is AppResult.Success -> {
                                    emitSideEffect(ZipViewerUiSideEffect.ShowToast("클립보드에 복사되었습니다. 카카오톡이나 메모장에 붙여넣으세요"))
                                }
                                is AppResult.Error -> {
                                    emitSideEffect(ZipViewerUiSideEffect.ShowToast("클립보드 복사 실패: ${copyResult.exception.message}"))
                                }
                                else -> {}
                            }
                        }
                        is AppResult.Error -> {
                            emitSideEffect(ZipViewerUiSideEffect.ShowToast("캐시 추출 실패: ${extractResult.exception.message}"))
                        }
                        else -> {}
                    }
                }
            }

            is ZipViewerUiEvent.ShareArchive -> {
                uiState.value.archive?.let {
                    emitSideEffect(ZipViewerUiSideEffect.ShareFile(it.absolutePath))
                }
            }

            is ZipViewerUiEvent.NavigateBack -> {
                emitSideEffect(ZipViewerUiSideEffect.NavigateBack)
            }
        }
    }

    private fun sampleArchive(): Archive = Archive(
        archiveId = "arc_jeju_01",
        fileName = "Jeju_Travel_archive_20260929.zip",
        absolutePath = "/storage/emulated/0/Pictures/Jeju_Travel_archive_20260929.zip",
        bucketId = "jeju_2026",
        bucketName = "제주도 여행 (2026)",
        originalTotalSizeBytes = 1_450_000_000L,
        compressedSizeBytes = 420_000_000L,
        compressionRatio = 0.71f,
        itemCount = 142,
        crc32Checksum = 0xABCD1234L
    )

    private fun sampleArchiveItems(): List<ArchiveItem> = (1..18).map { index ->
        ArchiveItem(
            archiveItemId = "item_$index",
            archiveId = "arc_jeju_01",
            entryName = "IMG_20260928_${140000 + index}.jpg",
            uncompressedSizeBytes = (2_500_000L..6_800_000L).random(),
            compressedSizeBytes = (700_000L..1_800_000L).random(),
            crc32 = 0x12345678L + index,
            mimeType = "image/jpeg",
            width = 3000,
            height = 4000,
            dateTakenEpochMs = System.currentTimeMillis() - (index * 3600000L)
        )
    }

    private fun extractEntriesFromZip(archivePath: String, archiveId: String): List<ArchiveItem> {
        val file = java.io.File(archivePath)
        if (!file.exists()) return emptyList()
        return try {
            val zipFile = net.lingala.zip4j.ZipFile(file)
            zipFile.fileHeaders.mapIndexed { index, header ->
                ArchiveItem(
                    archiveItemId = "${archiveId}_$index",
                    archiveId = archiveId,
                    entryName = header.fileName,
                    uncompressedSizeBytes = header.uncompressedSize,
                    compressedSizeBytes = header.compressedSize,
                    crc32 = header.crc,
                    mimeType = "image/jpeg",
                    width = 0,
                    height = 0,
                    dateTakenEpochMs = header.lastModifiedTimeEpoch
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
