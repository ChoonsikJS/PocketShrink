package com.pocketshrink.app.feature.swipe

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SwipeViewModel @Inject constructor(
    private val photoRepository: PhotoRepository,
    private val settingsRepository: com.pocketshrink.app.domain.repository.SettingsRepository
) : BaseViewModel<SwipeUiState, SwipeUiEvent, SwipeUiSideEffect>(
    initialState = SwipeUiState(isLoading = true)
) {

    private var isInitialized = false
    private var currentBucketId: String? = null
    private var currentBucketName: String? = null
    private var currentYearMonthKey: String? = null
    private var currentMonthTitle: String? = null

    fun setScreenshotMode(isScreenshot: Boolean) {
        if (isInitialized && uiState.value.isScreenshotMode == isScreenshot && currentBucketId == null && currentYearMonthKey == null && (uiState.value.photos.isNotEmpty() || uiState.value.processedCount > 0)) {
            return
        }
        isInitialized = true
        currentBucketId = null
        currentBucketName = null
        currentYearMonthKey = null
        currentMonthTitle = null
        setState { copy(isScreenshotMode = isScreenshot) }
        loadPhotos()
    }

    fun setFolderCleanupMode(bucketId: String, bucketName: String) {
        if (isInitialized && currentBucketId == bucketId && (uiState.value.photos.isNotEmpty() || uiState.value.processedCount > 0)) {
            return
        }
        isInitialized = true
        currentBucketId = bucketId
        currentBucketName = bucketName
        currentYearMonthKey = null
        currentMonthTitle = null
        setState { copy(isScreenshotMode = false) }
        loadPhotos()
    }

    fun setMonthCleanupMode(yearMonthKey: String, title: String) {
        if (isInitialized && currentYearMonthKey == yearMonthKey && (uiState.value.photos.isNotEmpty() || uiState.value.processedCount > 0)) {
            return
        }
        isInitialized = true
        currentBucketId = null
        currentBucketName = null
        currentYearMonthKey = yearMonthKey
        currentMonthTitle = title
        setState { copy(isScreenshotMode = false) }
        loadPhotos()
    }

    private fun loadPhotos() {
        viewModelScope.launch {
            // 1. 즉각 UI 표출 (DB 캐시에서 우선 0.01초 고속 로드)
            fetchAndApplyPhotos()

            // 2. 백그라운드 MediaStore 동기화 (비동기 병렬 실행)
            launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { photoRepository.syncMediaStore() }
                fetchAndApplyPhotos()
            }
        }
    }

    private suspend fun fetchAndApplyPhotos() {
        val excludedBuckets = settingsRepository.excludedBucketIds.value
        val allFolders = photoRepository.getAllFolders().firstOrNull() ?: emptyList()
        val persistedTrashed = runCatching { photoRepository.getTrashPendingPhotos() }.getOrDefault(emptyList())

        val (rawPhotos, sessionTitle) = when {
            currentBucketId != null -> {
                val bucketPhotos = runCatching {
                    photoRepository.getRecentActivePhotosByBucket(currentBucketId!!, currentBucketName, 150)
                }.getOrDefault(emptyList())
                bucketPhotos to "${currentBucketName ?: "폴더"} 정리"
            }
            currentYearMonthKey != null -> {
                val monthPhotos = runCatching {
                    val parts = currentYearMonthKey!!.split("-")
                    val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
                    val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
                    val cal = java.util.Calendar.getInstance().apply {
                        clear()
                        set(java.util.Calendar.YEAR, year)
                        set(java.util.Calendar.MONTH, month - 1)
                        set(java.util.Calendar.DAY_OF_MONTH, 1)
                    }
                    val startMs = cal.timeInMillis
                    cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    cal.set(java.util.Calendar.MINUTE, 59)
                    cal.set(java.util.Calendar.SECOND, 59)
                    cal.set(java.util.Calendar.MILLISECOND, 999)
                    val endMs = cal.timeInMillis
                    photoRepository.getActivePhotosInDateRange(startMs, endMs)
                }.getOrDefault(emptyList())
                monthPhotos to "${currentMonthTitle ?: currentYearMonthKey} 정리"
            }
            uiState.value.isScreenshotMode -> {
                val screenshots = runCatching {
                    photoRepository.getRecentScreenshots(SCREENSHOT_BATCH_SIZE)
                }.getOrDefault(emptyList())
                screenshots to "스크린샷 정리"
            }
            else -> {
                val recent = runCatching { photoRepository.getRecentActivePhotos(150) }.getOrDefault(emptyList())
                recent to "전체 사진 정리"
            }
        }

        // 백그라운드 재로드 도중 사용자가 스와이프한 결과를 덮어쓰지 않도록
        // 병합/필터링은 반드시 최신 상태(this)를 기준으로 원자적 reducer 안에서 수행
        setState {
            val mergedTrashed = (trashedPhotos + persistedTrashed).distinctBy { it.id }
            val excludedIds = buildSet {
                mergedTrashed.forEach { add(it.id) }
                keptPhotos.forEach { add(it.id) }
                activePhotoForFolder?.let { add(it.id) }
            }
            val filteredPhotos = rawPhotos.filter {
                it.bucketId !in excludedBuckets &&
                it.id !in excludedIds &&
                (!isScreenshotMode || !it.isKept)
            }
            val currentProcessed = processedCount.coerceAtLeast(mergedTrashed.size)
            copy(
                sessionTitle = sessionTitle,
                photos = filteredPhotos,
                trashedPhotos = mergedTrashed,
                folders = allFolders,
                totalCount = (currentProcessed + filteredPhotos.size).coerceAtLeast(filteredPhotos.size),
                processedCount = currentProcessed,
                isLoading = false
            )
        }
    }

    private fun checkAndHandleBatchCompletion(remainingPhotos: List<Photo>) {
        if (remainingPhotos.isEmpty()) {
            if (uiState.value.trashedPhotos.isNotEmpty()) {
                setState { copy(isReviewTrashSheetOpen = true) }
            } else {
                loadNextBatch()
            }
        }
    }

    private var loadBatchJob: kotlinx.coroutines.Job? = null

    fun loadNextBatch() {
        if (loadBatchJob?.isActive == true) return
        loadBatchJob = viewModelScope.launch {
            val excludedBuckets = settingsRepository.excludedBucketIds.value
            val pendingTrashedIds = uiState.value.trashedPhotos.map { it.id }.toSet()
            val pendingKeptIds = uiState.value.keptPhotos.map { it.id }.toSet()

            val rawPhotos = when {
                uiState.value.isScreenshotMode -> {
                    runCatching {
                        photoRepository.getRecentScreenshots(SCREENSHOT_BATCH_SIZE)
                    }.getOrDefault(emptyList())
                }
                currentBucketId != null -> {
                    runCatching {
                        photoRepository.getRecentActivePhotosByBucket(currentBucketId!!, currentBucketName, 150)
                    }.getOrDefault(emptyList())
                }
                currentYearMonthKey == null -> {
                    runCatching {
                        photoRepository.getRecentActivePhotos(150)
                    }.getOrDefault(emptyList())
                }
                else -> emptyList()
            }

            val nextPhotos = rawPhotos.filter {
                it.bucketId !in excludedBuckets &&
                it.id !in pendingTrashedIds &&
                it.id !in pendingKeptIds &&
                (!uiState.value.isScreenshotMode || !it.isKept)
            }

            if (nextPhotos.isNotEmpty()) {
                val newTotal = uiState.value.processedCount + nextPhotos.size
                setState {
                    copy(
                        photos = nextPhotos,
                        totalCount = newTotal
                    )
                }
            }
        }
    }

    override fun onEvent(event: SwipeUiEvent) {
        when (event) {
            is SwipeUiEvent.SwipeLeft -> {
                // Delete: 중복 클릭 방지 가드 (이미 처리된 사진 무시)
                if (uiState.value.photos.none { it.id == event.photo.id }) return

                val currentPhotos = uiState.value.photos.filter { it.id != event.photo.id }
                val newTrashed = uiState.value.trashedPhotos.filter { it.id != event.photo.id } + event.photo
                val newCount = (uiState.value.processedCount + 1).coerceAtMost(uiState.value.totalCount)

                viewModelScope.launch {
                    photoRepository.setTrashPending(listOf(event.photo.id), true)
                }

                setState {
                    copy(
                        photos = currentPhotos,
                        trashedPhotos = newTrashed,
                        processedCount = newCount,
                        lastUndoRecord = UndoRecord(
                            photo = event.photo,
                            actionType = UndoActionType.DELETE,
                            message = "사진 1장 삭제됨 (${event.photo.formattedSize})",
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                checkAndHandleBatchCompletion(currentPhotos)
            }

            is SwipeUiEvent.SwipeRight -> {
                // Keep: 중복 클릭 방지 가드 (이미 처리된 사진 무시)
                if (uiState.value.photos.none { it.id == event.photo.id }) return

                val currentPhotos = uiState.value.photos.filter { it.id != event.photo.id }
                val newKept = uiState.value.keptPhotos.filter { it.id != event.photo.id } + event.photo
                val newCount = (uiState.value.processedCount + 1).coerceAtMost(uiState.value.totalCount)

                viewModelScope.launch {
                    photoRepository.updatePhotoKeptStatus(listOf(event.photo.id), true)
                }

                setState {
                    copy(
                        photos = currentPhotos,
                        keptPhotos = newKept,
                        processedCount = newCount,
                        lastUndoRecord = UndoRecord(
                            photo = event.photo,
                            actionType = UndoActionType.KEEP,
                            message = "사진 1장 보관됨",
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                checkAndHandleBatchCompletion(currentPhotos)
            }

            is SwipeUiEvent.SwipeUp -> {
                // Open Folder Assign Sheet
                setState {
                    copy(
                        isFolderAssignSheetOpen = true,
                        activePhotoForFolder = event.photo
                    )
                }
            }

            is SwipeUiEvent.UndoLastAction -> {
                val lastRecord = uiState.value.lastUndoRecord ?: return
                val restoredPhoto = lastRecord.photo

                when (lastRecord.actionType) {
                    UndoActionType.DELETE -> {
                        viewModelScope.launch {
                            photoRepository.setTrashPending(listOf(restoredPhoto.id), false)
                        }
                    }
                    UndoActionType.KEEP -> {
                        viewModelScope.launch {
                            photoRepository.updatePhotoKeptStatus(listOf(restoredPhoto.id), false)
                        }
                    }
                    UndoActionType.MOVE_FOLDER -> {
                        val oldBucketId = lastRecord.oldBucketId
                        val oldBucketName = lastRecord.oldBucketName ?: "기존 폴더"
                        if (oldBucketId != null) {
                            viewModelScope.launch {
                                photoRepository.movePhotoToBucket(restoredPhoto.id, oldBucketId, oldBucketName)
                            }
                        }
                    }
                }

                val updatedPhotos = listOf(restoredPhoto) + uiState.value.photos.filter { it.id != restoredPhoto.id }
                val updatedTrashed = uiState.value.trashedPhotos.filter { it.id != restoredPhoto.id }
                val updatedKept = uiState.value.keptPhotos.filter { it.id != restoredPhoto.id }

                setState {
                    copy(
                        photos = updatedPhotos,
                        trashedPhotos = updatedTrashed,
                        keptPhotos = updatedKept,
                        processedCount = (processedCount - 1).coerceAtLeast(0),
                        lastUndoRecord = null
                    )
                }
            }

            is SwipeUiEvent.ClearUndo -> {
                setState { copy(lastUndoRecord = null) }
            }

            is SwipeUiEvent.OpenReviewTrashSheet -> {
                setState { copy(isReviewTrashSheetOpen = true) }
            }

            is SwipeUiEvent.DismissReviewTrashSheet -> {
                setState { copy(isReviewTrashSheetOpen = false) }
                if (uiState.value.photos.isEmpty() && uiState.value.trashedPhotos.isEmpty()) {
                    loadNextBatch()
                }
            }

            is SwipeUiEvent.ConfirmBatchDelete -> {
                val toDeleteIds = event.selectedPhotoIds.toSet()
                val allTrashed = uiState.value.trashedPhotos
                val unselectedPhotos = allTrashed.filterNot { it.id in toDeleteIds }
                val unselectedIds = unselectedPhotos.map { it.id }
                val deleteCount = event.selectedPhotoIds.size
                val keptCount = unselectedIds.size

                setState {
                    copy(
                        isReviewTrashSheetOpen = false,
                        trashedPhotos = emptyList(),
                        keptPhotos = keptPhotos + unselectedPhotos
                    )
                }

                viewModelScope.launch {
                    var deleteFailed = false
                    if (event.selectedPhotoIds.isNotEmpty()) {
                        val deleteResult = photoRepository.confirmDeletion(event.selectedPhotoIds)
                        if (deleteResult is AppResult.Error) {
                            deleteFailed = true
                        }
                    }
                    if (unselectedIds.isNotEmpty()) {
                        photoRepository.restoreFromTrash(unselectedIds)
                    }

                    val message = when {
                        deleteFailed -> "⚠️ 일부 사진 삭제에 실패했습니다."
                        deleteCount > 0 && keptCount > 0 -> "🗑️ ${deleteCount}장 삭제 완료 (${keptCount}장은 안전하게 보관되었습니다)"
                        deleteCount > 0 -> "🗑️ ${deleteCount}장의 사진이 완전히 삭제되었습니다."
                        else -> "↩️ ${keptCount}장의 사진이 보관 목록으로 안전하게 복원되었습니다."
                    }
                    emitSideEffect(SwipeUiSideEffect.ShowToast(message))

                    if (uiState.value.photos.isEmpty()) {
                        loadNextBatch()
                    }
                }
            }

            is SwipeUiEvent.CancelTrashForPhotos -> {
                val cancelIds = event.photoIds.toSet()
                val restoredPhotos = uiState.value.trashedPhotos.filter { it.id in cancelIds }
                val remainingTrashed = uiState.value.trashedPhotos.filterNot { it.id in cancelIds }

                setState {
                    copy(
                        trashedPhotos = remainingTrashed,
                        keptPhotos = keptPhotos + restoredPhotos,
                        isReviewTrashSheetOpen = remainingTrashed.isNotEmpty()
                    )
                }

                viewModelScope.launch {
                    photoRepository.restoreFromTrash(event.photoIds)
                    emitSideEffect(SwipeUiSideEffect.ShowToast("↩️ ${restoredPhotos.size}장의 사진이 보관 목록으로 복원되었습니다."))
                    if (remainingTrashed.isEmpty() && uiState.value.photos.isEmpty()) {
                        loadNextBatch()
                    }
                }
            }

            is SwipeUiEvent.OpenFolderAssignSheet -> {
                setState { copy(isFolderAssignSheetOpen = true) }
            }

            is SwipeUiEvent.DismissFolderAssignSheet -> {
                setState { copy(isFolderAssignSheetOpen = false, activePhotoForFolder = null) }
            }

            is SwipeUiEvent.AssignToFolder -> {
                val currentPhotos = uiState.value.photos.filter { it.id != event.photo.id }
                val targetFolderName = uiState.value.folders.find { it.bucketId == event.targetBucketId }?.bucketName ?: "지정 폴더"
                viewModelScope.launch {
                    photoRepository.movePhotoToBucket(event.photo.id, event.targetBucketId, targetFolderName)
                }
                val newCount = (uiState.value.processedCount + 1).coerceAtMost(uiState.value.totalCount)
                setState {
                    copy(
                        photos = currentPhotos,
                        isFolderAssignSheetOpen = false,
                        activePhotoForFolder = null,
                        processedCount = newCount,
                        lastUndoRecord = UndoRecord(
                            photo = event.photo,
                            actionType = UndoActionType.MOVE_FOLDER,
                            message = "'$targetFolderName' 폴더로 이동됨",
                            oldBucketId = event.photo.bucketId,
                            oldBucketName = event.photo.bucketName,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                checkAndHandleBatchCompletion(currentPhotos)
            }

            is SwipeUiEvent.CreateNewFolderAndAssign -> {
                val currentPhotos = uiState.value.photos.filter { it.id != event.photo.id }
                val newBucketId = "custom_" + Integer.toHexString(event.folderName.hashCode())
                viewModelScope.launch {
                    photoRepository.movePhotoToBucket(event.photo.id, newBucketId, event.folderName)
                    emitSideEffect(SwipeUiSideEffect.ShowToast("'${event.folderName}' 폴더 생성 및 사진 이동 완료"))
                }
                val newCount = (uiState.value.processedCount + 1).coerceAtMost(uiState.value.totalCount)
                setState {
                    copy(
                        photos = currentPhotos,
                        isFolderAssignSheetOpen = false,
                        activePhotoForFolder = null,
                        processedCount = newCount,
                        lastUndoRecord = UndoRecord(
                            photo = event.photo,
                            actionType = UndoActionType.MOVE_FOLDER,
                            message = "'${event.folderName}' 폴더로 이동됨",
                            oldBucketId = event.photo.bucketId,
                            oldBucketName = event.photo.bucketName,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                checkAndHandleBatchCompletion(currentPhotos)
            }

            is SwipeUiEvent.RefreshPhotos -> {
                loadPhotos()
                emitSideEffect(SwipeUiSideEffect.ShowToast("사진 목록을 새로고침했습니다."))
            }

            is SwipeUiEvent.NavigateBack -> {
                emitSideEffect(SwipeUiSideEffect.NavigateBack)
            }
        }
    }

    companion object {
        const val SCREENSHOT_BATCH_SIZE = 300
    }
}
