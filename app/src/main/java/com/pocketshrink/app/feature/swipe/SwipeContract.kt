package com.pocketshrink.app.feature.swipe

import android.net.Uri
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Photo

enum class UndoActionType {
    DELETE,
    KEEP,
    MOVE_FOLDER
}

data class UndoRecord(
    val photo: Photo,
    val actionType: UndoActionType,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class SwipeUiState(
    val sessionTitle: String = "사진 초고속 정리",
    val photos: List<Photo> = emptyList(),
    val totalCount: Int = 0,
    val processedCount: Int = 0,
    val trashedPhotos: List<Photo> = emptyList(),
    val keptPhotos: List<Photo> = emptyList(),
    val lastUndoRecord: UndoRecord? = null,
    val isReviewTrashSheetOpen: Boolean = false,
    val isFolderAssignSheetOpen: Boolean = false,
    val activePhotoForFolder: Photo? = null,
    val folders: List<com.pocketshrink.app.domain.model.Folder> = emptyList(),
    val isScreenshotMode: Boolean = false,
    val isLoading: Boolean = false
) : UiState {
    val progress: Float
        get() = if (totalCount > 0) processedCount.toFloat() / totalCount.toFloat() else 0f

    val totalTrashedBytes: Long
        get() = trashedPhotos.sumOf { it.sizeBytes }

    val formattedTrashedSize: String
        get() = when {
            totalTrashedBytes < 1024 -> "$totalTrashedBytes B"
            totalTrashedBytes < 1024 * 1024 -> String.format("%.1f KB", totalTrashedBytes / 1024.0)
            else -> String.format("%.1f MB", totalTrashedBytes / (1024.0 * 1024.0))
        }
}

sealed interface SwipeUiEvent : UiEvent {
    data class SwipeLeft(val photo: Photo) : SwipeUiEvent
    data class SwipeRight(val photo: Photo) : SwipeUiEvent
    data class SwipeUp(val photo: Photo) : SwipeUiEvent
    data object UndoLastAction : SwipeUiEvent
    data object ClearUndo : SwipeUiEvent
    data object OpenReviewTrashSheet : SwipeUiEvent
    data object DismissReviewTrashSheet : SwipeUiEvent
    data class ConfirmBatchDelete(val selectedPhotoIds: List<Long>) : SwipeUiEvent
    data class CancelTrashForPhotos(val photoIds: List<Long>) : SwipeUiEvent
    data object OpenFolderAssignSheet : SwipeUiEvent
    data object DismissFolderAssignSheet : SwipeUiEvent
    data class AssignToFolder(val targetBucketId: String, val photo: Photo) : SwipeUiEvent
    data class CreateNewFolderAndAssign(val folderName: String, val photo: Photo) : SwipeUiEvent
    data object RefreshPhotos : SwipeUiEvent
    data object NavigateBack : SwipeUiEvent
}

sealed interface SwipeUiSideEffect : UiSideEffect {
    data object NavigateBack : SwipeUiSideEffect
    data class ShowToast(val message: String) : SwipeUiSideEffect
    data class LaunchSystemTrashRequest(val photoUris: List<Uri>) : SwipeUiSideEffect
}
