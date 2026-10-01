package com.pocketshrink.app.data.repository

import android.content.Context
import com.pocketshrink.app.domain.repository.ArchiveLocationMode
import com.pocketshrink.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {

    companion object {
        private const val PREFS_NAME = "pocket_shrink_preferences"
        private const val KEY_SHOW_HIDDEN_FOLDERS = "key_show_hidden_folders"
        private const val KEY_ARCHIVE_LOCATION_MODE = "key_archive_location_mode"
        private const val KEY_EXCLUDED_BUCKET_IDS = "key_excluded_bucket_ids"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _showHiddenFolders = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_HIDDEN_FOLDERS, false)
    )
    override val showHiddenFolders: StateFlow<Boolean> = _showHiddenFolders.asStateFlow()

    private val _archiveLocationMode = MutableStateFlow(
        runCatching {
            val saved = prefs.getString(KEY_ARCHIVE_LOCATION_MODE, null)
            if (saved != null) ArchiveLocationMode.valueOf(saved) else ArchiveLocationMode.IN_FOLDER
        }.getOrDefault(ArchiveLocationMode.IN_FOLDER)
    )
    override val archiveLocationMode: StateFlow<ArchiveLocationMode> = _archiveLocationMode.asStateFlow()

    private val _excludedBucketIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_EXCLUDED_BUCKET_IDS, emptySet()) ?: emptySet()
    )
    override val excludedBucketIds: StateFlow<Set<String>> = _excludedBucketIds.asStateFlow()

    override suspend fun setShowHiddenFolders(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_HIDDEN_FOLDERS, show).apply()
        _showHiddenFolders.value = show
    }

    override suspend fun setArchiveLocationMode(mode: ArchiveLocationMode) {
        prefs.edit().putString(KEY_ARCHIVE_LOCATION_MODE, mode.name).apply()
        _archiveLocationMode.value = mode
    }

    override suspend fun setExcludedBucketIds(bucketIds: Set<String>) {
        prefs.edit().putStringSet(KEY_EXCLUDED_BUCKET_IDS, bucketIds).apply()
        _excludedBucketIds.value = bucketIds
    }

    override suspend fun toggleExcludeBucket(bucketId: String) {
        val current = _excludedBucketIds.value.toMutableSet()
        if (current.contains(bucketId)) {
            current.remove(bucketId)
        } else {
            current.add(bucketId)
        }
        setExcludedBucketIds(current)
    }
}
