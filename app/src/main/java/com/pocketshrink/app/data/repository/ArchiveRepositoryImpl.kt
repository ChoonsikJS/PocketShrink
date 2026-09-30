package com.pocketshrink.app.data.repository

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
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
    private val zipEngine: ZipArchiveEngine
) : ArchiveRepository {

    override fun getAllArchives(): Flow<List<Archive>> {
        return database.archiveDao().getAllArchivesFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getArchivesByFolder(bucketId: String): Flow<List<Archive>> {
        return database.archiveDao().getArchivesByFolderFlow(bucketId).map { list ->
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
        val rawParent = if (firstPhoto.filePath.isNotEmpty()) File(firstPhoto.filePath).parent else null
        val outputDir = when {
            rawParent != null && rawParent != "/storage/emulated/0" && rawParent != "/sdcard" && rawParent != "/storage/emulated/0/" -> rawParent
            folder?.relativePath?.takeIf { it.startsWith("/") && it != "/storage/emulated/0" && it != "/sdcard" } != null -> folder.relativePath
            else -> "/storage/emulated/0/Pictures/${firstPhoto.bucketName.ifBlank { "Pictures" }}"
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
            return AppResult.Error(AppException.GeneralException(failedResult!!.cause))
        }

        val comp = completedResult ?: return AppResult.Error(
            AppException.ZipIntegrityFailed(archiveName, 0L, 0L)
        )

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

        zipEngine.merge(
            archiveFilePath = existingArchiveEntity.absolutePath,
            itemsToCompress = zipTargets,
            compressionLevel = cLevel,
            isSmartCompression = isSmartCompression
        ).collect { progress ->
            when (progress) {
                is ZipProgress.Processing -> {
                    onProgress(progress.percentage, progress.currentFileName)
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
            return AppResult.Error(AppException.GeneralException(failedResult!!.cause))
        }

        val comp = completedResult ?: return AppResult.Error(
            AppException.ZipIntegrityFailed(existingArchiveEntity.fileName, 0L, 0L)
        )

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

        return AppResult.Success(updatedArchiveEntity.toDomain())
    }

    override suspend fun restoreArchivePhotos(
        archiveId: String,
        entryNames: List<String>,
        targetBucketName: String
    ): AppResult<List<Uri>> {
        val archive = database.archiveDao().getArchiveById(archiveId)
            ?: return AppResult.Error(AppException.FileNotFound("아카이브 정보를 찾을 수 없습니다: $archiveId"))

        var restoredUris: List<Uri> = emptyList()
        var error: Throwable? = null

        zipEngine.restoreEntries(
            archivePath = archive.absolutePath,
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

        // 🌟 복원된 아이템들은 archive_items 테이블에서 제거
        database.archiveDao().deleteItemsByEntryNames(archiveId, entryNames)
        val remainingCount = database.archiveDao().getItemCountForArchive(archiveId)
        val archiveFile = File(archive.absolutePath)

        if (remainingCount == 0 || !archiveFile.exists() || archiveFile.length() == 0L) {
            // 모든 사진이 복원되었거나 파일이 비었으면 아카이브 레코드 및 파일 완전 소각
            database.archiveDao().deleteArchive(archive)
            if (archiveFile.exists()) archiveFile.delete()
            MediaScannerConnection.scanFile(context, arrayOf(archive.absolutePath), null, null)
        } else {
            // 잔여 사진이 남아있으면 아카이브 메타데이터(사진 수, 줄어든 파일 용량) 실측 갱신
            database.archiveDao().updateArchive(
                archive.copy(
                    itemCount = remainingCount,
                    compressedSizeBytes = archiveFile.length()
                )
            )
            MediaScannerConnection.scanFile(context, arrayOf(archive.absolutePath), null, null)
        }

        return AppResult.Success(restoredUris)
    }

    override suspend fun getEntryInputStream(
        archivePath: String,
        entryName: String
    ): AppResult<InputStream> {
        return zipEngine.getEntryInputStream(archivePath, entryName)
    }

    override suspend fun getEntryThumbnailBitmap(
        archivePath: String,
        entryName: String,
        reqWidth: Int,
        reqHeight: Int
    ): AppResult<android.graphics.Bitmap> {
        return zipEngine.getEntryThumbnailBitmap(archivePath, entryName, reqWidth, reqHeight)
    }

    override suspend fun deleteArchive(archiveId: String): AppResult<Unit> {
        val archive = database.archiveDao().getArchiveById(archiveId) ?: return AppResult.Success(Unit)
        val file = File(archive.absolutePath)
        if (file.exists()) file.delete()
        database.archiveDao().deleteArchive(archive)
        return AppResult.Success(Unit)
    }

    override suspend fun extractEntryToCache(
        archivePath: String,
        entryName: String
    ): AppResult<File> {
        return zipEngine.extractEntryToCache(archivePath, entryName)
    }
}
