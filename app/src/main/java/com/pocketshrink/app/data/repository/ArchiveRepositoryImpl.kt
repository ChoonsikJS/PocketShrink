package com.pocketshrink.app.data.repository

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import com.pocketshrink.app.core.common.result.AppException
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.core.zip.ZipArchiveEngine
import com.pocketshrink.app.core.zip.ZipProgress
import com.pocketshrink.app.core.zip.ZipTargetItem
import com.pocketshrink.app.data.local.AppDatabase
import com.pocketshrink.app.data.local.entity.ArchiveEntity
import com.pocketshrink.app.data.local.entity.ArchiveItemEntity
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.ArchiveItem
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.ArchiveRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import net.lingala.zip4j.model.enums.CompressionLevel
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArchiveRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val zipEngine: ZipArchiveEngine,
    private val settingsRepository: com.pocketshrink.app.domain.repository.SettingsRepository,
    private val archiveProgressManager: com.pocketshrink.app.core.archive.ArchiveProgressManager
) : ArchiveRepository {

    override fun getAllArchives(): Flow<List<Archive>> {
        return database.archiveDao().getAllArchivesFlow().map { list ->
            val backupDir = java.io.File(android.os.Environment.getExternalStorageDirectory(), "pocketshrink/backup_archive")
            val backupFiles = if (backupDir.exists()) {
                backupDir.listFiles()?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }?.toList() ?: emptyList()
            } else emptyList()

            val entityFileNames = list.map { it.fileName }.toSet()

            val updatedList = list.map { entity ->
                val backupFile = backupFiles.firstOrNull { it.name == entity.fileName }
                val isBackup = entity.bucketId == "backup_archive" ||
                    entity.absolutePath.contains("backup_archive") ||
                    backupFile != null
                if (isBackup) {
                    val resolvedPath = backupFile?.absolutePath ?: entity.absolutePath
                    entity.copy(
                        bucketId = "backup_archive",
                        bucketName = "백업 보관소",
                        absolutePath = resolvedPath
                    ).toDomain()
                } else {
                    entity.toDomain()
                }
            }.toMutableList()

            // Room DB에 없지만 backup_archive 폴더에 존재하는 파일들 추가
            backupFiles.filterNot { it.name in entityFileNames }.forEach { bFile ->
                updatedList.add(
                    Archive(
                        archiveId = bFile.name,
                        fileName = bFile.name,
                        absolutePath = bFile.absolutePath,
                        bucketId = "backup_archive",
                        bucketName = "백업 보관소",
                        originalTotalSizeBytes = bFile.length() * 2,
                        compressedSizeBytes = bFile.length(),
                        compressionRatio = 0.5f,
                        itemCount = 1,
                        crc32Checksum = 0L,
                        createdAtEpochMs = bFile.lastModified()
                    )
                )
            }

            updatedList
        }
    }

    override fun getArchivesByFolder(bucketId: String, folderName: String?): Flow<List<Archive>> {
        return database.archiveDao().getArchivesByFolderFlow(bucketId, folderName).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getArchiveItems(archiveId: String): Flow<List<ArchiveItem>> {
        return database.archiveDao().getItemsForArchiveFlow(archiveId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getTotalSavedBytes(): Flow<Long> {
        return database.archiveDao().getTotalSavedBytesFlow().map { it ?: 0L }
    }

    override suspend fun getArchiveById(archiveId: String): Archive? {
        return database.archiveDao().getArchiveById(archiveId)?.toDomain()
    }

    override suspend fun compressFolderPhotos(
        bucketId: String,
        targetPhotos: List<Photo>,
        compressionLevel: Int,
        isSmartCompression: Boolean,
        customArchiveName: String?,
        onProgress: (percentage: Float, currentFile: String) -> Unit
    ): AppResult<Archive> {
        if (targetPhotos.isEmpty()) {
            return AppResult.Error(AppException.FileNotFound("선택된 사진이 없습니다."))
        }

        val firstPhoto = targetPhotos.first()
        val folder = database.folderDao().getFolderById(bucketId)
        val rawParent = firstPhoto.filePath?.let { File(it).parent }
        val isDedicated = settingsRepository.archiveLocationMode.value == com.pocketshrink.app.domain.repository.ArchiveLocationMode.DEDICATED_FOLDER
        val outputDir = if (isDedicated) {
            val dedicated = File(Environment.getExternalStorageDirectory(), "PocketShrink/Archives")
            if (!dedicated.exists()) dedicated.mkdirs()
            dedicated.absolutePath
        } else {
            when {
                rawParent != null && rawParent != "/storage/emulated/0" && rawParent != "/sdcard" && rawParent != "/storage/emulated/0/" -> rawParent
                folder?.relativePath?.takeIf { it.startsWith("/") && it != "/storage/emulated/0" && it != "/sdcard" } != null -> folder.relativePath
                else -> "/storage/emulated/0/Pictures/${firstPhoto.bucketName.ifBlank { "Pictures" }}"
            }
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val archiveName = customArchiveName?.takeIf { it.isNotBlank() }?.removeSuffix(".zip")
            ?: "${firstPhoto.bucketName}_archive_$timestamp"
        val archiveId = UUID.randomUUID().toString()

        val zipTargets = targetPhotos.map { photo ->
            ZipTargetItem(
                mediaStoreUri = photo.uri,
                sourceFilePath = photo.filePath,
                entryFileName = photo.fileName,
                sizeBytes = photo.sizeBytes
            )
        }

        val cLevel = when (compressionLevel) {
            1 -> CompressionLevel.FASTEST
            3 -> CompressionLevel.FASTER
            7 -> CompressionLevel.HIGHER
            9 -> CompressionLevel.ULTRA
            else -> CompressionLevel.NORMAL
        }

        var completedResult: ZipProgress.Completed? = null
        var failedResult: ZipProgress.Failed? = null

        archiveProgressManager.startCompression(firstPhoto.bucketName, targetPhotos.size)

        zipEngine.compress(
            outputDirectoryPath = outputDir,
            archiveName = archiveName,
            itemsToCompress = zipTargets,
            compressionLevel = cLevel,
            isSmartCompression = isSmartCompression
        ).collect { progress ->
            when (progress) {
                is ZipProgress.Processing -> {
                    onProgress(progress.percentage, progress.currentFileName)
                    val count = (progress.percentage * targetPhotos.size).toInt().coerceIn(0, targetPhotos.size)
                    archiveProgressManager.updateProgress(
                        current = count,
                        total = targetPhotos.size,
                        fileName = progress.currentFileName,
                        percentage = progress.percentage
                    )
                }
                is ZipProgress.Completed -> {
                    completedResult = progress
                }
                is ZipProgress.Failed -> {
                    failedResult = progress
                }
                else -> Unit
            }
        }

        if (failedResult != null) {
            archiveProgressManager.reset()
            return AppResult.Error(AppException.GeneralException(failedResult!!.cause))
        }

        val comp = completedResult ?: run {
            archiveProgressManager.reset()
            return AppResult.Error(
                AppException.ZipIntegrityFailed(archiveName, 0L, 0L)
            )
        }

        // 아카이브 엔티티 생성 및 Room 저장
        val archiveEntity = ArchiveEntity(
            archiveId = archiveId,
            fileName = "$archiveName.zip",
            absolutePath = comp.archiveFilePath,
            bucketId = bucketId,
            bucketName = firstPhoto.bucketName,
            originalTotalSizeBytes = comp.originalTotalBytes,
            compressedSizeBytes = comp.archiveSizeBytes,
            compressionRatio = comp.compressionRatio,
            itemCount = targetPhotos.size,
            crc32Checksum = 0L,
            createdAtEpochMs = System.currentTimeMillis()
        )
        database.archiveDao().insertArchive(archiveEntity)

        // 내부 엔트리 아이템 저장
        val items = targetPhotos.map { photo ->
            ArchiveItemEntity(
                archiveItemId = UUID.randomUUID().toString(),
                archiveId = archiveId,
                entryName = photo.fileName,
                originalMediaStoreId = photo.id,
                uncompressedSizeBytes = photo.sizeBytes,
                compressedSizeBytes = (photo.sizeBytes * (1.0f - comp.compressionRatio)).toLong(),
                crc32 = 0L,
                mimeType = photo.mimeType,
                width = photo.width,
                height = photo.height,
                dateTakenEpochMs = photo.dateTakenEpochMs
            )
        }
        database.archiveDao().insertArchiveItems(items)

        // 원본 사진 상태 업데이트 (is_archived = 1)
        database.photoDao().markAsArchived(targetPhotos.map { it.id }, archiveId)

        val savedBytes = (comp.originalTotalBytes - comp.archiveSizeBytes).coerceAtLeast(0L)
        archiveProgressManager.finishCompression(archiveEntity.fileName, savedBytes)

        return AppResult.Success(archiveEntity.toDomain())
    }

    override suspend fun mergePhotosToArchive(
        archiveId: String,
        targetPhotos: List<Photo>,
        compressionLevel: Int,
        isSmartCompression: Boolean,
        onProgress: (percentage: Float, currentFile: String) -> Unit
    ): AppResult<Archive> {
        if (targetPhotos.isEmpty()) {
            return AppResult.Error(AppException.FileNotFound("선택된 사진이 없습니다."))
        }

        val existingArchiveEntity = database.archiveDao().getArchiveById(archiveId)
            ?: return AppResult.Error(AppException.FileNotFound("아카이브 정보를 찾을 수 없습니다: $archiveId"))

        val targetFile = File(existingArchiveEntity.absolutePath)
        if (!targetFile.exists()) {
            return AppResult.Error(AppException.FileNotFound("디스크에 아카이브 파일이 존재하지 않습니다: ${existingArchiveEntity.absolutePath}"))
        }

        val zipTargets = targetPhotos.map { photo ->
            ZipTargetItem(
                mediaStoreUri = photo.uri,
                sourceFilePath = photo.filePath,
                entryFileName = photo.fileName,
                sizeBytes = photo.sizeBytes
            )
        }

        val cLevel = when (compressionLevel) {
            1 -> CompressionLevel.FASTEST
            3 -> CompressionLevel.FASTER
            7 -> CompressionLevel.HIGHER
            9 -> CompressionLevel.ULTRA
            else -> CompressionLevel.NORMAL
        }

        var completedResult: ZipProgress.Completed? = null
        var failedResult: ZipProgress.Failed? = null

        archiveProgressManager.startCompression(existingArchiveEntity.bucketName, targetPhotos.size)

        zipEngine.merge(
            archiveFilePath = existingArchiveEntity.absolutePath,
            itemsToCompress = zipTargets,
            compressionLevel = cLevel,
            isSmartCompression = isSmartCompression
        ).collect { progress ->
            when (progress) {
                is ZipProgress.Processing -> {
                    onProgress(progress.percentage, progress.currentFileName)
                    val count = (progress.percentage * targetPhotos.size).toInt().coerceIn(0, targetPhotos.size)
                    archiveProgressManager.updateProgress(
                        current = count,
                        total = targetPhotos.size,
                        fileName = progress.currentFileName,
                        percentage = progress.percentage
                    )
                }
                is ZipProgress.Completed -> {
                    completedResult = progress
                }
                is ZipProgress.Failed -> {
                    failedResult = progress
                }
                else -> Unit
            }
        }

        if (failedResult != null) {
            archiveProgressManager.reset()
            return AppResult.Error(AppException.GeneralException(failedResult!!.cause))
        }

        val comp = completedResult ?: run {
            archiveProgressManager.reset()
            return AppResult.Error(
                AppException.ZipIntegrityFailed(existingArchiveEntity.fileName, 0L, 0L)
            )
        }

        val newOriginalTotalSize = existingArchiveEntity.originalTotalSizeBytes + targetPhotos.sumOf { it.sizeBytes }
        val newCompressedSize = comp.archiveSizeBytes
        val newRatio = if (newOriginalTotalSize > 0) {
            (1.0f - (newCompressedSize.toFloat() / newOriginalTotalSize)).coerceIn(0f, 1f)
        } else 0f
        val newItemCount = existingArchiveEntity.itemCount + targetPhotos.size

        val updatedArchiveEntity = existingArchiveEntity.copy(
            originalTotalSizeBytes = newOriginalTotalSize,
            compressedSizeBytes = newCompressedSize,
            compressionRatio = newRatio,
            itemCount = newItemCount
        )
        database.archiveDao().updateArchive(updatedArchiveEntity)

        // 신규 아이템 엔트리 DB 추가
        val items = targetPhotos.map { photo ->
            ArchiveItemEntity(
                archiveItemId = UUID.randomUUID().toString(),
                archiveId = archiveId,
                entryName = photo.fileName,
                originalMediaStoreId = photo.id,
                uncompressedSizeBytes = photo.sizeBytes,
                compressedSizeBytes = (photo.sizeBytes * (1.0f - newRatio)).toLong(),
                crc32 = 0L,
                mimeType = photo.mimeType,
                width = photo.width,
                height = photo.height,
                dateTakenEpochMs = photo.dateTakenEpochMs
            )
        }
        database.archiveDao().insertArchiveItems(items)

        // 원본 사진 상태 업데이트 (is_archived = 1)
        database.photoDao().markAsArchived(targetPhotos.map { it.id }, archiveId)

        val savedBytes = (updatedArchiveEntity.originalTotalSizeBytes - updatedArchiveEntity.compressedSizeBytes).coerceAtLeast(0L)
        archiveProgressManager.finishCompression(updatedArchiveEntity.fileName, savedBytes)

        return AppResult.Success(updatedArchiveEntity.toDomain())
    }

    override suspend fun restoreArchivePhotos(
        archiveId: String,
        entryNames: List<String>,
        targetBucketName: String
    ): AppResult<List<Uri>> {
        val dbArchive = database.archiveDao().getArchiveById(archiveId)
        val backupDir = File(Environment.getExternalStorageDirectory(), "pocketshrink/backup_archive")

        val actualFilePath = when {
            dbArchive != null && File(dbArchive.absolutePath).exists() -> dbArchive.absolutePath
            dbArchive != null && File(backupDir, dbArchive.fileName).exists() -> File(backupDir, dbArchive.fileName).absolutePath
            File(backupDir, archiveId).exists() -> File(backupDir, archiveId).absolutePath
            else -> dbArchive?.absolutePath ?: ""
        }

        if (actualFilePath.isBlank() || !File(actualFilePath).exists()) {
            return AppResult.Error(AppException.FileNotFound("아카이브 실물 파일을 찾을 수 없습니다: $actualFilePath"))
        }

        val archiveFile = File(actualFilePath)
        var restoredUris: List<Uri> = emptyList()
        var error: Throwable? = null

        zipEngine.restoreEntries(
            archivePath = actualFilePath,
            entryNames = entryNames,
            targetBucketName = targetBucketName
        ).collect { progress ->
            when (progress) {
                is com.pocketshrink.app.core.zip.ZipRestoreProgress.Completed -> {
                    restoredUris = progress.restoredUris
                }
                is com.pocketshrink.app.core.zip.ZipRestoreProgress.Failed -> {
                    error = progress.cause
                }
                else -> Unit
            }
        }

        if (error != null) {
            return AppResult.Error(AppException.GeneralException(error!!))
        }

        if (restoredUris.isNotEmpty()) {
            if (dbArchive != null) {
                if (entryNames.isEmpty()) {
                    database.archiveDao().deleteItemsByArchiveId(archiveId)
                } else {
                    database.archiveDao().deleteItemsByEntryNames(archiveId, entryNames)
                }
                val remainingCount = database.archiveDao().getItemCountForArchive(archiveId)

                if (remainingCount == 0 || !archiveFile.exists() || archiveFile.length() == 0L) {
                    database.archiveDao().deleteArchive(dbArchive)
                    if (archiveFile.exists()) archiveFile.delete()
                    MediaScannerConnection.scanFile(context, arrayOf(archiveFile.absolutePath), null, null)
                } else {
                    database.archiveDao().updateArchive(
                        dbArchive.copy(
                            itemCount = remainingCount,
                            compressedSizeBytes = archiveFile.length(),
                            absolutePath = actualFilePath
                        )
                    )
                    MediaScannerConnection.scanFile(context, arrayOf(archiveFile.absolutePath), null, null)
                }
            } else {
                if (entryNames.isEmpty() || !archiveFile.exists() || archiveFile.length() == 0L) {
                    if (archiveFile.exists()) archiveFile.delete()
                    MediaScannerConnection.scanFile(context, arrayOf(archiveFile.absolutePath), null, null)
                }
            }
        }

        return AppResult.Success(restoredUris)
    }

    private fun resolveArchiveFilePath(path: String): String {
        val file = File(path)
        if (file.exists()) return path
        val backupFile = File(Environment.getExternalStorageDirectory(), "pocketshrink/backup_archive/${file.name}")
        if (backupFile.exists()) return backupFile.absolutePath
        return path
    }

    // ZIP 썸네일 전용 인메모리 LruCache (스크롤 시 중복 압축해제 I/O 100% 제거)
    private val thumbnailCache = object : android.util.LruCache<String, android.graphics.Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt().coerceAtLeast(1024)
    ) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    override suspend fun getEntryInputStream(
        archivePath: String,
        entryName: String
    ): AppResult<InputStream> {
        return zipEngine.getEntryInputStream(resolveArchiveFilePath(archivePath), entryName)
    }

    override suspend fun getEntryThumbnailBitmap(
        archivePath: String,
        entryName: String,
        reqWidth: Int,
        reqHeight: Int
    ): AppResult<android.graphics.Bitmap> {
        val resolvedPath = resolveArchiveFilePath(archivePath)
        val cacheKey = "$resolvedPath:$entryName:${reqWidth}x${reqHeight}"
        val cached = thumbnailCache.get(cacheKey)
        if (cached != null && !cached.isRecycled) {
            return AppResult.Success(cached)
        }
        val result = zipEngine.getEntryThumbnailBitmap(resolvedPath, entryName, reqWidth, reqHeight)
        if (result is AppResult.Success) {
            thumbnailCache.put(cacheKey, result.data)
        }
        return result
    }

    override suspend fun deleteArchive(archiveId: String): AppResult<Unit> {
        val archive = database.archiveDao().getArchiveById(archiveId) ?: return AppResult.Success(Unit)
        val file = File(archive.absolutePath)
        if (file.exists()) file.delete()
        thumbnailCache.evictAll()
        database.archiveDao().deleteArchive(archive)
        return AppResult.Success(Unit)
    }

    override suspend fun extractEntryToCache(
        archivePath: String,
        entryName: String
    ): AppResult<File> {
        return zipEngine.extractEntryToCache(archivePath, entryName)
    }

    override suspend fun moveArchiveToDedicatedFolder(archiveId: String): AppResult<Archive> = withContext(Dispatchers.IO) {
        runCatching {
            val entity = database.archiveDao().getArchiveById(archiveId)
                ?: return@withContext AppResult.Error(AppException.FileNotFound("아카이브 정보를 찾을 수 없습니다: $archiveId"))

            val sourceFile = File(entity.absolutePath)
            if (!sourceFile.exists()) {
                return@withContext AppResult.Error(AppException.FileNotFound("아카이브 파일이 존재하지 않습니다: ${entity.absolutePath}"))
            }

            val dedicatedDir = File(Environment.getExternalStorageDirectory(), "PocketShrink/Archives")
            if (!dedicatedDir.exists()) {
                dedicatedDir.mkdirs()
            }

            val targetFile = File(dedicatedDir, sourceFile.name)
            if (targetFile.absolutePath != sourceFile.absolutePath) {
                val moved = if (sourceFile.renameTo(targetFile)) {
                    true
                } else {
                    sourceFile.copyTo(targetFile, overwrite = true)
                    sourceFile.delete()
                }

                if (!moved || !targetFile.exists()) {
                    return@withContext AppResult.Error(AppException.GeneralException(Exception("아카이브 파일 이동 실패")))
                }
            }

            val updatedEntity = entity.copy(
                absolutePath = targetFile.absolutePath,
                bucketId = "backup_archive",
                bucketName = "백업 보관소"
            )
            database.archiveDao().insertArchive(updatedEntity)
            updatedEntity.toDomain()
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }
}
