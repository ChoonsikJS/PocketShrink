package com.pocketshrink.app.feature.settings

import androidx.lifecycle.viewModelScope
import com.pocketshrink.app.core.common.base.BaseViewModel
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.repository.ArchiveLocationMode
import com.pocketshrink.app.domain.repository.PhotoRepository
import com.pocketshrink.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val showHiddenFolders: Boolean = false,
    val archiveLocationMode: ArchiveLocationMode = ArchiveLocationMode.IN_FOLDER,
    val excludedBucketIds: Set<String> = emptySet(),
    val allFolders: List<Folder> = emptyList(),
    val isArchiveLocationDialogVisible: Boolean = false,
    val isExcludedFoldersSheetVisible: Boolean = false,
    val appVersion: String = "1.0.2 (Build 11)"
) : UiState

sealed interface SettingsUiEvent : UiEvent {
    data class ToggleShowHiddenFolders(val enabled: Boolean) : SettingsUiEvent
    data class SetArchiveLocationMode(val mode: ArchiveLocationMode) : SettingsUiEvent
    data class ToggleExcludeBucket(val bucketId: String) : SettingsUiEvent
    object ShowArchiveLocationDialog : SettingsUiEvent
    object DismissArchiveLocationDialog : SettingsUiEvent
    object ShowExcludedFoldersSheet : SettingsUiEvent
    object DismissExcludedFoldersSheet : SettingsUiEvent
}

sealed interface SettingsUiSideEffect : UiSideEffect {
    data class ShowToast(val message: String) : SettingsUiSideEffect
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val photoRepository: PhotoRepository
) : BaseViewModel<SettingsUiState, SettingsUiEvent, SettingsUiSideEffect>(
    initialState = SettingsUiState()
) {

    init {
        viewModelScope.launch {
            settingsRepository.showHiddenFolders.collect { show ->
                setState { copy(showHiddenFolders = show) }
            }
        }
        viewModelScope.launch {
            settingsRepository.archiveLocationMode.collect { mode ->
                setState { copy(archiveLocationMode = mode) }
            }
        }
        viewModelScope.launch {
            settingsRepository.excludedBucketIds.collect { excludedIds ->
                setState { copy(excludedBucketIds = excludedIds) }
            }
        }
        viewModelScope.launch {
            photoRepository.getAllFolders().collect { folders ->
                setState { copy(allFolders = folders) }
            }
        }
    }

    override fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.ToggleShowHiddenFolders -> {
                viewModelScope.launch {
                    settingsRepository.setShowHiddenFolders(event.enabled)
                    emitSideEffect(
                        SettingsUiSideEffect.ShowToast(
                            if (event.enabled) "숨김 폴더를 표시합니다." else "숨김 폴더를 숨깁니다."
                        )
                    )
                }
            }
            is SettingsUiEvent.SetArchiveLocationMode -> {
                viewModelScope.launch {
                    settingsRepository.setArchiveLocationMode(event.mode)
                    setState { copy(isArchiveLocationDialogVisible = false) }
                    emitSideEffect(
                        SettingsUiSideEffect.ShowToast("압축 저장 위치가 '${event.mode.title}'(으)로 설정되었습니다.")
                    )
                }
            }
            is SettingsUiEvent.ToggleExcludeBucket -> {
                viewModelScope.launch {
                    settingsRepository.toggleExcludeBucket(event.bucketId)
                }
            }
            is SettingsUiEvent.ShowArchiveLocationDialog -> {
                setState { copy(isArchiveLocationDialogVisible = true) }
            }
            is SettingsUiEvent.DismissArchiveLocationDialog -> {
                setState { copy(isArchiveLocationDialogVisible = false) }
            }
            is SettingsUiEvent.ShowExcludedFoldersSheet -> {
                setState { copy(isExcludedFoldersSheetVisible = true) }
            }
            is SettingsUiEvent.DismissExcludedFoldersSheet -> {
                setState { copy(isExcludedFoldersSheetVisible = false) }
            }
        }
    }
}
