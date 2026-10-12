package com.pocketshrink.app.feature.archive

import androidx.activity.result.IntentSenderRequest
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.ArchiveItem
import com.pocketshrink.app.domain.model.Photo

data class ArchiveUiState(
    val archives: List<Archive> = emptyList(),
    val selectedArchive: Archive? = null,
    val archiveItems: List<ArchiveItem> = emptyList(),
    val selectedItemNames: Set<String> = emptySet(),
    val isCompressing: Boolean = false,
    val compressionProgress: Float = 0f,
    val currentCompressingFileName: String = "",
    val isRestoring: Boolean = false,
    val totalSavedBytes: Long = 0L,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) : UiState {
    val selectedCount: Int get() = selectedItemNames.size
    val formattedTotalSaved: String
        get() = when {
            totalSavedBytes < 1024 -> "$totalSavedBytes B"
            totalSavedBytes < 1024 * 1024 -> String.format("%.1f KB", totalSavedBytes / 1024.0)
            totalSavedBytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", totalSavedBytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", totalSavedBytes / (1024.0 * 1024.0 * 1024.0))
        }
}

sealed interface ArchiveEvent : UiEvent {
    data object LoadArchives : ArchiveEvent
    data class SelectArchive(val archive: Archive) : ArchiveEvent
    data class ToggleItemSelection(val entryName: String) : ArchiveEvent
    data object SelectAllItems : ArchiveEvent
    data object ClearItemSelection : ArchiveEvent
    data class CompressFolder(
        val bucketId: String,
        val photos: List<Photo>,
        val compressionLevel: Int = 5
    ) : ArchiveEvent
    data class RestoreSelected(val targetBucketName: String) : ArchiveEvent
    data class DeleteArchive(val archiveId: String) : ArchiveEvent
    data object Refresh : ArchiveEvent
}

sealed interface ArchiveSideEffect : UiSideEffect {
    data class ShowToast(val message: String) : ArchiveSideEffect
    data class ShowCompressionCompleteDialog(val archive: Archive) : ArchiveSideEffect
    data class RequestOriginalDeletion(val intentSenderRequest: IntentSenderRequest) : ArchiveSideEffect
    data class NavigateToArchiveViewer(val archiveId: String) : ArchiveSideEffect
}
