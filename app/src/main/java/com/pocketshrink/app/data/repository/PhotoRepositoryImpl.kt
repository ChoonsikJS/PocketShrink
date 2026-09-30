package com.pocketshrink.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.data.local.AppDatabase
import com.pocketshrink.app.data.local.entity.toEntity
import com.pocketshrink.app.data.mediastore.MediaStoreScanner
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.FolderCategoryTag
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import android.content.Context
import android.database.ContentObserver
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val mediaStoreScanner: MediaStoreScanner
) : PhotoRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var syncJob: Job? = null

    init {
        registerMediaStoreObserver()
    }

    private fun registerMediaStoreObserver() {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                syncJob?.cancel()
                syncJob = repositoryScope.launch {
                    delay(300L)
                    syncMediaStore()
                }
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
        }
    }

    override fun getPhotosPaging(bucketId: String?): Flow<PagingData<Photo>> {
        return Pager(
            config = PagingConfig(pageSize = 50, enablePlaceholders = false),
            pagingSourceFactory = {
                if (bucketId.isNullOrEmpty()) {
                    database.photoDao().getAllActivePhotosPaging()
                } else {
                    database.photoDao().getPhotosByBucketPaging(bucketId)
                }
            }
        ).flow.map { pagingData ->
            pagingData.map { it.toDomain() }
        }
    }

    override fun getScreenshots(): Flow<List<Photo>> {
        return database.photoDao().getScreenshotsFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getPhotosByBucket(bucketId: String): Flow<List<Photo>> {
        return database.photoDao().getPhotosByBucketFlow(bucketId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun movePhotoToBucket(
        photoId: Long,
        newBucketId: String,
        newBucketName: String
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val entities = database.photoDao().getPhotosByIds(listOf(photoId))
            val photoEntity = entities.firstOrNull()

            var newFilePath: String? = null
            if (photoEntity != null && photoEntity.filePath.isNotBlank()) {
                val sourceFile = File(photoEntity.filePath)
                if (sourceFile.exists()) {
                    val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                    val targetDir = File(picturesDir, newBucketName)
                    if (!targetDir.exists()) {
                        targetDir.mkdirs()
                    }
                    var destFile = File(targetDir, sourceFile.name)
                    if (destFile.exists() && destFile.absolutePath != sourceFile.absolutePath) {
                        val baseName = sourceFile.nameWithoutExtension
                        val ext = sourceFile.extension
                        destFile = File(targetDir, "${baseName}_${System.currentTimeMillis()}.$ext")
                    }

                    val moved = sourceFile.renameTo(destFile)
                    if (!moved) {
                        sourceFile.copyTo(destFile, overwrite = true)
                        sourceFile.delete()
                    }
                    newFilePath = destFile.absolutePath

                    // MediaScanner로 구 경로 및 신규 경로 색인 즉각 동기화
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(sourceFile.absolutePath, destFile.absolutePath),
                        null,
                        null
                    )
                }
            }

            database.photoDao().updatePhotoBucket(
                photoId = photoId,
                newBucketId = newBucketId,
                newBucketName = newBucketName,
                newFilePath = newFilePath ?: (photoEntity?.filePath ?: "")
            )

            val existing = database.folderDao().getFolderById(newBucketId)
            if (existing == null) {
                database.folderDao().insertFolder(
                    com.pocketshrink.app.data.local.entity.FolderEntity(
                        bucketId = newBucketId,
                        bucketName = newBucketName,
                        relativePath = "Pictures/$newBucketName",
                        photoCount = 1,
                        totalSizeBytes = photoEntity?.sizeBytes ?: 0L,
                        coverPhotoUri = photoEntity?.uriString,
                        isPinned = false,
                        customCategoryTag = null
                    )
                )
            } else {
                database.folderDao().insertFolder(
                    existing.copy(
                        photoCount = existing.photoCount + 1,
                        totalSizeBytes = existing.totalSizeBytes + (photoEntity?.sizeBytes ?: 0L),
                        coverPhotoUri = photoEntity?.uriString ?: existing.coverPhotoUri
                    )
                )
            }
            Unit
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }

    override suspend fun createFolder(name: String, tag: FolderCategoryTag?): AppResult<Folder> = withContext(Dispatchers.IO) {
        runCatching {
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val newDir = File(picturesDir, name)
            if (!newDir.exists()) {
                newDir.mkdirs()
            }
            val bucketId = "custom_${Math.abs(name.hashCode())}"
            val entity = com.pocketshrink.app.data.local.entity.FolderEntity(
                bucketId = bucketId,
                bucketName = name,
                relativePath = "Pictures/$name",
                photoCount = 0,
                totalSizeBytes = 0L,
                coverPhotoUri = null,
                isPinned = false,
                customCategoryTag = tag?.name
            )
            database.folderDao().insertFolder(entity)
            entity.toDomain()
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }

    override suspend fun getRecentActivePhotos(limit: Int): List<Photo> {
        return database.photoDao().getRecentActivePhotos(limit).map { it.toDomain() }
    }

    override fun getAllActivePhotos(): Flow<List<Photo>> {
        return database.photoDao().getAllActivePhotosFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getActivePhotosInDateRange(startEpochMs: Long, endEpochMs: Long): List<Photo> {
        return database.photoDao().getActivePhotosInDateRange(startEpochMs, endEpochMs).map { it.toDomain() }
    }

    override fun getAllFolders(): Flow<List<Folder>> {
        return database.folderDao().getAllFoldersFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun syncMediaStore(): AppResult<Int> = withContext(Dispatchers.IO) {
        val scanResult = mediaStoreScanner.scanAllPhotos()
        if (scanResult is AppResult.Error) return@withContext scanResult

        val photos = (scanResult as AppResult.Success).data
        val keptIds = database.photoDao().getKeptPhotoIds().toSet()
        val trashIds = database.photoDao().getTrashPendingPhotoIds().toSet()
        val archivedEntities = database.photoDao().getArchivedPhotos().associateBy { it.mediaStoreId }

        val entities = photos.map { photo ->
            val existingArchived = archivedEntities[photo.id]
            photo.toEntity().copy(
                isKept = photo.id in keptIds,
                isTrashPending = photo.id in trashIds,
                isArchived = existingArchived?.isArchived ?: false,
                archiveId = existingArchived?.archiveId
            )
        }
        database.photoDao().insertPhotos(entities)

        val activeIds = photos.map { it.id }
        if (activeIds.isNotEmpty()) {
            database.photoDao().deletePhotosNotIn(activeIds)
        } else {
            database.photoDao().deleteAllPhotos()
        }

        val foldersResult = mediaStoreScanner.scanFolders()
        if (foldersResult is AppResult.Success) {
            val scannedFolders = foldersResult.data.toMutableList()
            // 물리 디렉토리(Pictures/) 아래 존재하는 폴더들도 보존하여 빈 폴더가 삭제되지 않도록 처리
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            if (picturesDir.exists() && picturesDir.isDirectory) {
                picturesDir.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
                    val dirName = dir.name
                    val existsInScanned = scannedFolders.any { it.bucketName.equals(dirName, ignoreCase = true) }
                    if (!existsInScanned) {
                        val bucketId = "custom_${Math.abs(dirName.hashCode())}"
                        scannedFolders.add(
                            com.pocketshrink.app.domain.model.Folder(
                                bucketId = bucketId,
                                bucketName = dirName,
                                relativePath = "Pictures/$dirName",
                                photoCount = 0,
                                totalSizeBytes = 0L,
                                coverPhotoUri = null,
                                isPinned = false,
                                customCategoryTag = null
                            )
                        )
                    }
                }
            }

            database.folderDao().upsertFolders(scannedFolders.map { it.toEntity() })
            val activeBucketIds = scannedFolders.map { it.bucketId }
            if (activeBucketIds.isNotEmpty()) {
                database.folderDao().deleteFoldersNotIn(activeBucketIds)
            } else {
                database.folderDao().deleteAllFolders()
            }
        }

        AppResult.Success(photos.size)
    }

    override suspend fun updateFolderCategory(
        bucketId: String,
        tag: FolderCategoryTag?
    ): AppResult<Unit> {
        database.folderDao().updateCategoryTag(bucketId, tag?.name)
        return AppResult.Success(Unit)
    }

    override suspend fun setTrashPending(
        photoIds: List<Long>,
        isPending: Boolean
    ): AppResult<Unit> {
        database.photoDao().updateTrashPendingStatus(photoIds, isPending)
        return AppResult.Success(Unit)
    }

    override suspend fun confirmDeletion(photoIds: List<Long>): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val entities = database.photoDao().getPhotosByIds(photoIds)
            val contentResolver = context.contentResolver

            entities.forEach { entity ->
                // 1. 디스크 상의 물리 파일 직접 삭제
                if (entity.filePath.isNotBlank()) {
                    val file = File(entity.filePath)
                    if (file.exists()) {
                        file.delete()
                    }
                }

                // 2. MediaStore ContentResolver 레코드 삭제
                val uri = runCatching { Uri.parse(entity.uriString) }.getOrNull()
                if (uri != null) {
                    runCatching {
                        contentResolver.delete(uri, null, null)
                    }
                }

                // 3. MediaScanner 동기화
                if (entity.filePath.isNotBlank()) {
                    runCatching {
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(entity.filePath),
                            null,
                            null
                        )
                    }
                }
            }

            // 4. Room DB 레코드 최종 삭제
            database.photoDao().deletePhotosByIds(photoIds)
            Unit
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }

    override suspend fun getRecentActivePhotosByBucket(bucketId: String, folderName: String?, limit: Int): List<Photo> {
        return database.photoDao().getRecentActivePhotosByBucket(bucketId, folderName, limit).map { it.toDomain() }
    }

    override suspend fun updatePhotoKeptStatus(
        photoIds: List<Long>,
        isKept: Boolean
    ): AppResult<Unit> {
        database.photoDao().updatePhotoKeptStatus(photoIds, isKept)
        return AppResult.Success(Unit)
    }

    override suspend fun deleteFolder(bucketId: String): AppResult<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val folder = database.folderDao().getFolderById(bucketId)
            val photos = database.photoDao().getPhotosByBucket(bucketId)
            val contentResolver = context.contentResolver
            val backedUpArchives = mutableListOf<String>()

            // 1. 아카이브 자동 안전 백업 파이프라인 (/sdcard/pocketshrink/backup_archive/)
            val backupDir = File(Environment.getExternalStorageDirectory(), "pocketshrink/backup_archive").apply {
                if (!exists()) mkdirs()
            }
            val folderArchives = database.archiveDao().getArchivesByBucket(bucketId)

            if (folder != null) {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val folderDir = File(picturesDir, folder.bucketName)
                if (folderDir.exists()) {
                    // 폴더 내 존재하는 모든 .zip 파일 백업 디렉토리로 안전 이동
                    folderDir.listFiles()?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }?.forEach { zipFile ->
                        var destFile = File(backupDir, zipFile.name)
                        if (destFile.exists() && destFile.absolutePath != zipFile.absolutePath) {
                            destFile = File(backupDir, "${zipFile.nameWithoutExtension}_${System.currentTimeMillis()}.zip")
                        }
                        val moved = zipFile.renameTo(destFile)
                        if (!moved) {
                            zipFile.copyTo(destFile, overwrite = true)
                            zipFile.delete()
                        }
                        backedUpArchives.add(zipFile.name)

                        // Room DB 아카이브 정보 갱신
                        val matchingEntity = database.archiveDao().findArchiveByFile(zipFile.name, zipFile.absolutePath)
                            ?: folderArchives.firstOrNull { it.fileName == zipFile.name || it.absolutePath == zipFile.absolutePath }
                        if (matchingEntity != null) {
                            database.archiveDao().insertArchive(
                                matchingEntity.copy(
                                    bucketId = "backup_archive",
                                    bucketName = "백업 보관소",
                                    absolutePath = destFile.absolutePath
                                )
                            )
                        } else {
                            database.archiveDao().insertArchive(
                                com.pocketshrink.app.data.local.entity.ArchiveEntity(
                                    archiveId = java.util.UUID.randomUUID().toString(),
                                    fileName = destFile.name,
                                    absolutePath = destFile.absolutePath,
                                    bucketId = "backup_archive",
                                    bucketName = "백업 보관소",
                                    originalTotalSizeBytes = destFile.length() * 2,
                                    compressedSizeBytes = destFile.length(),
                                    compressionRatio = 0.5f,
                                    itemCount = 1,
                                    crc32Checksum = 0L,
                                    createdAtEpochMs = System.currentTimeMillis()
                                )
                            )
                        }
                    }

                    // 2. 사진 파일 삭제
                    photos.forEach { entity ->
                        if (entity.filePath.isNotBlank()) {
                            val file = File(entity.filePath)
                            if (file.exists()) file.delete()
                        }
                        val uri = runCatching { Uri.parse(entity.uriString) }.getOrNull()
                        if (uri != null) {
                            runCatching { contentResolver.delete(uri, null, null) }
                        }
                    }

                    // 3. 폴더 디렉토리 최종 삭제
                    folderDir.deleteRecursively()
                }
            }

            database.photoDao().deletePhotosByBucket(bucketId)
            database.folderDao().deleteFolderById(bucketId)
            syncMediaStore()
            backedUpArchives.toList()
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }

    override suspend fun moveFolderAsSubfolder(sourceBucketId: String, targetBucketId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFolder = database.folderDao().getFolderById(sourceBucketId) ?: return@runCatching Unit
            val targetFolder = database.folderDao().getFolderById(targetBucketId) ?: return@runCatching Unit
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)

            val sourceDir = File(picturesDir, sourceFolder.bucketName)
            val targetDir = File(picturesDir, targetFolder.bucketName)
            if (!targetDir.exists()) targetDir.mkdirs()

            val destDir = File(targetDir, sourceFolder.bucketName)
            if (sourceDir.exists()) {
                val moved = sourceDir.renameTo(destDir)
                if (!moved) {
                    sourceDir.copyRecursively(destDir, overwrite = true)
                    sourceDir.deleteRecursively()
                }
            }

            val scannedFiles = destDir.walkTopDown().filter { it.isFile }.map { it.absolutePath }.toList()
            if (scannedFiles.isNotEmpty()) {
                MediaScannerConnection.scanFile(context, scannedFiles.toTypedArray(), null, null)
            }

            syncMediaStore()
            Unit
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }

    override suspend fun mergeFolderPhotos(sourceBucketId: String, targetBucketId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFolder = database.folderDao().getFolderById(sourceBucketId) ?: return@runCatching Unit
            val targetFolder = database.folderDao().getFolderById(targetBucketId) ?: return@runCatching Unit
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)

            val sourceDir = File(picturesDir, sourceFolder.bucketName)
            val targetDir = File(picturesDir, targetFolder.bucketName)
            if (!targetDir.exists()) targetDir.mkdirs()

            val movedFiles = mutableListOf<String>()
            val photos = database.photoDao().getPhotosByBucket(sourceBucketId)

            photos.forEach { photoEntity ->
                if (photoEntity.filePath.isNotBlank()) {
                    val srcFile = File(photoEntity.filePath)
                    if (srcFile.exists()) {
                        var dstFile = File(targetDir, srcFile.name)
                        if (dstFile.exists()) {
                            val baseName = srcFile.nameWithoutExtension
                            val ext = srcFile.extension
                            dstFile = File(targetDir, "${baseName}_${System.currentTimeMillis()}.$ext")
                        }
                        val moved = srcFile.renameTo(dstFile)
                        if (!moved) {
                            srcFile.copyTo(dstFile, overwrite = true)
                            srcFile.delete()
                        }
                        movedFiles.add(dstFile.absolutePath)
                        movedFiles.add(srcFile.absolutePath)
                    }
                }
            }

            if (sourceDir.exists() && (sourceDir.listFiles()?.isEmpty() == true)) {
                sourceDir.delete()
            }

            if (movedFiles.isNotEmpty()) {
                MediaScannerConnection.scanFile(context, movedFiles.toTypedArray(), null, null)
            }

            database.folderDao().deleteFolderById(sourceBucketId)
            syncMediaStore()
            Unit
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }
}
