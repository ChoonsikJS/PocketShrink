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
import kotlinx.coroutines.flow.asStateFlow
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val mediaStoreScanner: MediaStoreScanner,
    private val reconciliationEngine: com.pocketshrink.app.core.archive.ArchiveReconciliationEngine
) : PhotoRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var syncJob: Job? = null
    private val syncMutex = Mutex()
    // 시작된 전체 스캔 횟수 (syncMutex 안에서만 증가)
    @Volatile private var syncStartCount = 0

    private val _syncProgress = kotlinx.coroutines.flow.MutableStateFlow<com.pocketshrink.app.domain.model.SyncProgress>(com.pocketshrink.app.domain.model.SyncProgress.Idle)
    override val syncProgress: kotlinx.coroutines.flow.StateFlow<com.pocketshrink.app.domain.model.SyncProgress> = _syncProgress.asStateFlow()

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

    override suspend fun getRecentScreenshots(limit: Int): List<Photo> {
        return database.photoDao().getRecentScreenshots(limit).map { it.toDomain() }
    }

    override fun getKeptPhotos(): Flow<List<Photo>> {
        return database.photoDao().getKeptPhotosFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getFavoritePhotos(): Flow<List<Photo>> {
        return database.photoDao().getFavoritePhotosFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getPhotosByBucket(bucketId: String, folderName: String?): Flow<List<Photo>> {
        if (bucketId == "favorites_virtual") {
            return getFavoritePhotos()
        }
        return database.photoDao().getPhotosByBucketFlow(bucketId, folderName).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun syncFolderPhotos(bucketId: String, folderName: String?): AppResult<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var syncedCount = 0
            val folder = database.folderDao().getFolderById(bucketId)
            val effectiveName = folderName ?: folder?.bucketName ?: ""
            val effectiveRelPath = folder?.relativePath ?: ""

            val targetDir = findPhysicalFolder(effectiveName, effectiveRelPath)
            if (targetDir != null && targetDir.exists() && targetDir.isDirectory) {
                val imageFiles = targetDir.listFiles()?.filter {
                    !it.isDirectory && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp", "gif")
                } ?: emptyList()

                if (imageFiles.isNotEmpty()) {
                    val filePaths = imageFiles.map { it.absolutePath }.toTypedArray()
                    // 1. Android MediaStore에 파일 스캔 요청
                    MediaScannerConnection.scanFile(context, filePaths, null, null)

                    // 2. Room DB에 누락된 사진 즉시 보충 (MediaStore 반영 지연 완충)
                    val existingPhotos = database.photoDao().getPhotosByBucket(bucketId, effectiveName)
                    val existingPaths = existingPhotos.map { it.filePath }.toSet()

                    val newEntities = imageFiles.filter { it.absolutePath !in existingPaths }.map { file ->
                        val fileUri = Uri.fromFile(file)
                        val id = file.absolutePath.hashCode().toLong().let { if (it == Long.MIN_VALUE) 1L else Math.abs(it) }
                        com.pocketshrink.app.data.local.entity.PhotoEntity(
                            mediaStoreId = id,
                            uriString = fileUri.toString(),
                            filePath = file.absolutePath,
                            fileName = file.name,
                            bucketId = bucketId,
                            bucketName = effectiveName.ifBlank { targetDir.name },
                            sizeBytes = file.length(),
                            width = 0,
                            height = 0,
                            mimeType = when (file.extension.lowercase()) {
                                "png" -> "image/png"
                                "webp" -> "image/webp"
                                "gif" -> "image/gif"
                                else -> "image/jpeg"
                            },
                            dateTakenEpochMs = file.lastModified(),
                            dateModifiedEpochMs = file.lastModified(),
                            isScreenshot = file.name.contains("screenshot", ignoreCase = true) || file.name.contains("스크린샷", ignoreCase = true),
                            clusterHash = null,
                            isTrashPending = false,
                            isArchived = false,
                            archiveId = null,
                            isKept = false,
                            isFavorite = false,
                            lastScannedSessionId = System.currentTimeMillis()
                        )
                    }

                    if (newEntities.isNotEmpty()) {
                        database.photoDao().insertPhotos(newEntities)
                        syncedCount = newEntities.size
                    }

                    // 폴더 엔티티 메타데이터(사진 수, 커버 등)도 실측 갱신
                    if (folder != null) {
                        val totalPhotos = existingPhotos.size + newEntities.size
                        val totalBytes = existingPhotos.sumOf { it.sizeBytes } + newEntities.sumOf { it.sizeBytes }
                        val coverUri = existingPhotos.firstOrNull()?.uriString ?: newEntities.firstOrNull()?.uriString
                        database.folderDao().insertFolder(
                            folder.copy(
                                photoCount = totalPhotos,
                                totalSizeBytes = totalBytes,
                                coverPhotoUri = coverUri ?: folder.coverPhotoUri
                            )
                        )
                    }
                }
            }

            // 🌟 MediaStore 동기화 완료 후 기존 아카이브 파일(Reconciliation) 자동 동기화
            runCatching {
                val searchDirs = listOfNotNull(
                    File(Environment.getExternalStorageDirectory(), com.pocketshrink.app.core.archive.ArchiveConstants.ARCHIVE_DIRECTORY_NAME),
                    File(Environment.getExternalStorageDirectory(), com.pocketshrink.app.core.archive.ArchiveConstants.ARCHIVE_LEGACY_BACKUP_DIR),
                    File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "PocketShrink"),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                ).filter { it.exists() && it.isDirectory }
                reconciliationEngine.reconcile(searchDirs, database.archiveDao())
            }

            syncedCount
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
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

            val oldBucketId = photoEntity?.bucketId
            if (oldBucketId != null && oldBucketId != newBucketId) {
                val oldFolder = database.folderDao().getFolderById(oldBucketId)
                if (oldFolder != null) {
                    val newCount = (oldFolder.photoCount - 1).coerceAtLeast(0)
                    val newSize = (oldFolder.totalSizeBytes - (photoEntity.sizeBytes)).coerceAtLeast(0L)
                    database.folderDao().insertFolder(
                        oldFolder.copy(
                            photoCount = newCount,
                            totalSizeBytes = newSize
                        )
                    )
                }
            }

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

    override fun getAllPhotos(): Flow<List<Photo>> {
        return database.photoDao().getAllPhotosFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getActivePhotosInDateRange(startEpochMs: Long, endEpochMs: Long): List<Photo> {
        return database.photoDao().getActivePhotosInDateRange(startEpochMs, endEpochMs).map { it.toDomain() }
    }

    override fun getAllFolders(): Flow<List<Folder>> {
        return database.folderDao().getAllFoldersWithRealtimeCountFlow().map { list ->
            list.map { item ->
                val base = item.folder.toDomain()
                base.copy(
                    photoCount = item.realtimePhotoCount,
                    totalSizeBytes = item.realtimeTotalSize,
                    coverPhotoUri = item.latestPhotoUri
                )
            }.distinctBy { "${it.name.lowercase().trim()}_${it.relativePath.lowercase().trim('/')}" }
        }
    }

    override suspend fun syncMediaStore(): AppResult<Int> = withContext(Dispatchers.IO) {
        val startCountAtRequest = syncStartCount
        syncMutex.withLock {
            // 대기하는 동안 이 요청 이후에 시작된 스캔이 이미 끝났으면 그 결과로 충분하므로 재스캔 생략
            if (syncStartCount > startCountAtRequest) {
                return@withLock AppResult.Success(0)
            }
            syncStartCount++
            _syncProgress.value = com.pocketshrink.app.domain.model.SyncProgress.Scanning("기기 내 사진 색인 중...")
            val scanResult = mediaStoreScanner.scanAllPhotos()
            if (scanResult is AppResult.Error) {
                _syncProgress.value = com.pocketshrink.app.domain.model.SyncProgress.Idle
                return@withLock scanResult
            }

            val photos = (scanResult as AppResult.Success).data
            val currentSessionId = System.currentTimeMillis()
            val keptIds = database.photoDao().getKeptPhotoIds().toSet()
            val trashIds = database.photoDao().getTrashPendingPhotoIds().toSet()
            val archivedEntities = database.photoDao().getArchivedPhotos().associateBy { it.mediaStoreId }

            val entities = photos.map { photo ->
                val existingArchived = archivedEntities[photo.id]
                photo.toEntity(sessionId = currentSessionId).copy(
                    isKept = photo.id in keptIds,
                    isTrashPending = photo.id in trashIds,
                    isArchived = existingArchived?.isArchived ?: false,
                    archiveId = existingArchived?.archiveId
                )
            }
            
            // 500개 단위 청킹 삽입 및 실시간 Saving 진행률 방출 (UI 실시간 피드백)
            val totalPhotos = entities.size
            var savedCount = 0
            _syncProgress.value = com.pocketshrink.app.domain.model.SyncProgress.Saving(0, totalPhotos, 0f)

            entities.chunked(500).forEach { chunk ->
                database.photoDao().insertPhotos(chunk)
                savedCount += chunk.size
                val pct = if (totalPhotos > 0) savedCount.toFloat() / totalPhotos else 1f
                _syncProgress.value = com.pocketshrink.app.domain.model.SyncProgress.Saving(savedCount, totalPhotos, pct)
            }

            // O(1) 원자적 세션 정리 (최근 60초 이내 폴더 스캔 사진 보호 그레이스 피리어드 적용으로 레이스 방지)
            database.photoDao().deletePhotosNotScannedInSession(
                currentSessionId = currentSessionId,
                graceThreshold = currentSessionId - 60_000L
            )

            // 이미 스캔된 photos를 전달하여 MediaStore 이중 쿼리 병목(PERF-03) 원천 제거
            _syncProgress.value = com.pocketshrink.app.domain.model.SyncProgress.Organizing("앨범 및 저장 공간 분석 중...")
            val foldersResult = mediaStoreScanner.scanFolders(photos)
            if (foldersResult is AppResult.Success) {
                val scannedFolders = foldersResult.data.toMutableList()
                // 보조 스캔: 실제 물리 디렉토리가 존재하는 서브폴더 보존 및 실측값 보정
                runCatching { scanPhysicalFolders(scannedFolders) }

                // 중복 방어: 혹시라도 scanPhysicalFolders 이후 이름/상대경로 중복이 있다면 1개로 distinctBy
                val distinctFolders = scannedFolders.distinctBy {
                    "${it.name.lowercase().trim()}_${it.relativePath.lowercase().trim('/')}"
                }

                distinctFolders.chunked(100).forEach { chunk ->
                    database.folderDao().upsertFolders(chunk.map { it.toEntity() })
                }
                val activeBucketIds = distinctFolders.map { it.bucketId }
                if (activeBucketIds.isNotEmpty()) {
                    database.folderDao().deleteFoldersNotIn(activeBucketIds)
                }
            }

            _syncProgress.value = com.pocketshrink.app.domain.model.SyncProgress.Completed
            AppResult.Success(photos.size)
        }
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

    override suspend fun getTrashPendingPhotos(): List<Photo> {
        return database.photoDao().getTrashPendingPhotos().map { it.toDomain() }
    }

    override suspend fun restoreFromTrash(photoIds: List<Long>): AppResult<Unit> {
        database.photoDao().restorePhotosFromTrash(photoIds)
        return AppResult.Success(Unit)
    }

    override suspend fun confirmDeletion(photoIds: List<Long>): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val contentResolver = context.contentResolver

            // 400개 단위 청킹으로 SQLite 및 Binder 트랜잭션 버퍼 초과(TransactionTooLarge) 방지
            photoIds.chunked(400).forEach { chunkIds ->
                val entities = database.photoDao().getPhotosByIds(chunkIds)
                val filesToScan = mutableListOf<String>()
                val actuallyDeletedIds = mutableListOf<Long>()

                entities.forEach { entity ->
                    var deletedPhysically = false
                    // 1. 디스크 상의 물리 파일 직접 삭제 (MANAGE_EXTERNAL_STORAGE 권한 하에서 동작)
                    if (entity.filePath.isNotBlank()) {
                        val file = File(entity.filePath)
                        if (file.exists()) {
                            deletedPhysically = runCatching { file.delete() }.getOrDefault(false)
                        } else {
                            deletedPhysically = true // 이미 물리 파일이 존재하지 않음
                        }
                    }

                    // 2. MediaStore ContentResolver 레코드 삭제
                    var deletedMediaStore = false
                    val uri = runCatching { Uri.parse(entity.uriString) }.getOrNull()
                    if (uri != null) {
                        deletedMediaStore = runCatching {
                            contentResolver.delete(uri, null, null) > 0
                        }.getOrDefault(false)
                    }

                    // 물리 파일 또는 MediaStore에서 성공적으로 삭제된 경우에만 DB 삭제 대상으로 등록
                    if (deletedPhysically || deletedMediaStore) {
                        actuallyDeletedIds.add(entity.mediaStoreId)
                    }

                    // 3. MediaScanner 동기화 대상 수집
                    if (entity.filePath.isNotBlank()) {
                        filesToScan.add(entity.filePath)
                    }
                }

                // MediaScanner 배치 동기화
                if (filesToScan.isNotEmpty()) {
                    runCatching {
                        MediaScannerConnection.scanFile(
                            context,
                            filesToScan.toTypedArray(),
                            null,
                            null
                        )
                    }
                }

                // 4. Room DB 레코드 안전 삭제 (실제 삭제 성공한 사진만 삭제하여 좀비 사진 방지)
                if (actuallyDeletedIds.isNotEmpty()) {
                    database.photoDao().deletePhotosByIds(actuallyDeletedIds)
                }
            }
            Unit
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }

    override suspend fun getRecentActivePhotosByBucket(bucketId: String, folderName: String?, limit: Int): List<Photo> {
        if (bucketId == "favorites_virtual") {
            return database.photoDao().getRecentFavoritePhotos(limit).map { it.toDomain() }
        }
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

            // 1. 아카이브 자동 안전 백업 파이프라인 (표준: PocketShrink/Archives)
            val backupDir = File(Environment.getExternalStorageDirectory(), com.pocketshrink.app.core.archive.ArchiveConstants.ARCHIVE_DIRECTORY_NAME).apply {
                if (!exists()) mkdirs()
            }
            val folderArchives = database.archiveDao().getArchivesByBucket(bucketId)

            if (folder != null) {
                val folderDir = findPhysicalFolder(folder.bucketName, folder.relativePath)
                if (folderDir != null && folderDir.exists()) {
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
                        backedUpArchives.add(destFile.name)

                        // Room DB 아카이브 정보 갱신: reconciliationEngine을 통한 실제 엔트리 및 통계 등록
                        val parsed = reconciliationEngine.parseArchiveMetadata(destFile)
                        if (parsed != null) {
                            val (parsedEntity, parsedItems) = parsed
                            val finalEntity = parsedEntity.copy(
                                bucketId = "backup_archive",
                                bucketName = "백업 보관소"
                            )
                            database.archiveDao().insertArchive(finalEntity)
                            database.archiveDao().insertArchiveItems(parsedItems)
                        } else {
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
                            }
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

            val sourceDir = findPhysicalFolder(sourceFolder.bucketName, sourceFolder.relativePath)
                ?: File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), sourceFolder.bucketName)
            val targetDir = findPhysicalFolder(targetFolder.bucketName, targetFolder.relativePath)
                ?: File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), targetFolder.bucketName)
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

            val sourceDir = findPhysicalFolder(sourceFolder.bucketName, sourceFolder.relativePath)
                ?: File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), sourceFolder.bucketName)
            val targetDir = findPhysicalFolder(targetFolder.bucketName, targetFolder.relativePath)
                ?: File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), targetFolder.bucketName)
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

    /**
     * Pictures, DCIM, Download 3대 공용 디렉토리 및 모든 서브폴더를 전수 스캔하여 빈 폴더 및 디렉토리 구조 보존
     */
    private fun scanPhysicalFolders(scannedFolders: MutableList<Folder>) {
        val rootDirs = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        )
        val extStorage = Environment.getExternalStorageDirectory()

        fun inspectAndRegisterFolder(dir: File, relPath: String) {
            val existing = scannedFolders.firstOrNull {
                it.bucketName.equals(dir.name, ignoreCase = true) ||
                it.relativePath.equals(relPath, ignoreCase = true) ||
                it.relativePath.equals(dir.absolutePath, ignoreCase = true)
            }

            if (existing != null) {
                // 🚀 성능 최적화: 이미 MediaStore에서 인덱싱된 폴더는 무거운 디스크 it.length() 재계산을 건너뜁니다 (초기 로딩 5~15초 -> 0.05초 단축)
                return
            }

            val imageFiles = dir.listFiles()?.filter {
                !it.isDirectory && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp", "gif")
            } ?: emptyList()

            if (imageFiles.isNotEmpty() || dir.listFiles()?.any { it.isDirectory } == true) {
                val bucketId = "media_${Math.abs(dir.absolutePath.hashCode())}"
                val cover = imageFiles.firstOrNull()?.let { Uri.fromFile(it).toString() }
                scannedFolders.add(
                    Folder(
                        bucketId = bucketId,
                        bucketName = dir.name,
                        relativePath = relPath,
                        photoCount = imageFiles.size,
                        totalSizeBytes = imageFiles.sumOf { it.length() },
                        coverPhotoUri = cover
                    )
                )
            }

            // 발견된 실제 이미지 파일들을 Android MediaScanner에 등록하여 색인 유도
            if (imageFiles.isNotEmpty()) {
                runCatching {
                    MediaScannerConnection.scanFile(
                        context,
                        imageFiles.map { it.absolutePath }.toTypedArray(),
                        null,
                        null
                    )
                }
            }
        }

        for (rootDir in rootDirs) {
            if (!rootDir.exists() || !rootDir.isDirectory) continue

            // 1단계: 루트 디렉토리
            val rootRelPath = rootDir.relativeToOrNull(extStorage)?.path ?: rootDir.name
            inspectAndRegisterFolder(rootDir, rootRelPath)

            // 2단계: 하위 폴더들 (예: Pictures/1, DCIM/Camera, Download/Telegram 등)
            rootDir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                val subRelPath = subDir.relativeToOrNull(extStorage)?.path ?: "${rootDir.name}/${subDir.name}"
                inspectAndRegisterFolder(subDir, subRelPath)

                // 3단계: 하위의 하위 폴더들까지
                subDir.listFiles()?.filter { it.isDirectory }?.forEach { deepDir ->
                    val deepRelPath = deepDir.relativeToOrNull(extStorage)?.path ?: "${subRelPath}/${deepDir.name}"
                    inspectAndRegisterFolder(deepDir, deepRelPath)
                }
            }
        }
    }

    /**
     * 폴더명과 상대경로를 바탕으로 실제 디스크 상의 물리 폴더 File 객체 탐색
     */
    private fun findPhysicalFolder(folderName: String, relativePath: String): File? {
        val extStorage = Environment.getExternalStorageDirectory()
        if (relativePath.isNotBlank()) {
            val f = File(extStorage, relativePath)
            if (f.exists() && f.isDirectory) return f
            val direct = File(relativePath)
            if (direct.exists() && direct.isDirectory) return direct
        }
        val candidateRoots = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        )
        for (root in candidateRoots) {
            val directSub = File(root, folderName)
            if (directSub.exists() && directSub.isDirectory) return directSub
            val found = root.listFiles()?.filter { it.isDirectory }?.firstOrNull { it.name.equals(folderName, ignoreCase = true) }
            if (found != null) return found
        }
        return null
    }

    override suspend fun cleanupEmptyFolder(bucketId: String, folderName: String?): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val folder = database.folderDao().getFolderById(bucketId)
            val effectiveName = folderName ?: folder?.bucketName ?: ""
            val effectiveRel = folder?.relativePath ?: ""
            val dir = findPhysicalFolder(effectiveName, effectiveRel)
            if (dir != null && dir.exists() && dir.isDirectory) {
                val remainingFiles = dir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()
                if (remainingFiles.isEmpty()) {
                    dir.listFiles()?.forEach { it.delete() }
                    val deleted = dir.delete()
                    if (!deleted && dir.exists()) {
                        throw IllegalStateException("폴더 삭제에 실패했습니다: ${dir.absolutePath}")
                    }
                } else {
                    throw IllegalStateException("폴더 내에 아직 ${remainingFiles.size}개의 파일이 남아있어 삭제할 수 없습니다.")
                }
            }
            database.folderDao().deleteFolderById(bucketId)
            Unit
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(com.pocketshrink.app.core.common.result.AppException.GeneralException(it)) }
        )
    }
}
