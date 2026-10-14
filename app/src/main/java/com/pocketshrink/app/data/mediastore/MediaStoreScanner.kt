package com.pocketshrink.app.data.mediastore

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import com.pocketshrink.app.core.common.result.AppException
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.Photo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver get() = context.contentResolver

    companion object {
        private val BASE_PROJECTION = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE,
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.DATA
        )

        private val PROJECTION: Array<String> = run {
            val list = BASE_PROJECTION.toMutableList()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                list.add(MediaStore.Images.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                list.add(MediaStore.Images.Media.IS_FAVORITE)
            }
            list.toTypedArray()
        }

        /**
         * 사진의 파일 경로를 바탕으로 정규화된 상대 경로를 추출합니다.
         */
        fun getCanonicalFolderKey(photo: Photo): String {
            val rawPath = photo.filePath.replace('\\', '/')
            val relPath = when {
                rawPath.contains("/storage/emulated/0/") -> rawPath.substringAfter("/storage/emulated/0/").substringBeforeLast('/', "")
                rawPath.contains("/sdcard/") -> rawPath.substringAfter("/sdcard/").substringBeforeLast('/', "")
                rawPath.contains("/storage/self/primary/") -> rawPath.substringAfter("/storage/self/primary/").substringBeforeLast('/', "")
                rawPath.isNotBlank() && rawPath.contains('/') -> rawPath.substringBeforeLast('/', "")
                else -> photo.bucketName
            }.trim('/').lowercase()

            return if (relPath.isNotBlank()) relPath else photo.bucketName.trim().lowercase()
        }

        /**
         * 파일 경로에서 가상 스토리지 접두사를 제거한 깨끗한 상대 경로를 추출합니다.
         */
        fun extractCleanRelativePath(filePath: String, bucketName: String): String {
            val rawPath = filePath.replace('\\', '/')
            val relPath = when {
                rawPath.contains("/storage/emulated/0/") -> rawPath.substringAfter("/storage/emulated/0/").substringBeforeLast('/', "")
                rawPath.contains("/sdcard/") -> rawPath.substringAfter("/sdcard/").substringBeforeLast('/', "")
                rawPath.contains("/storage/self/primary/") -> rawPath.substringAfter("/storage/self/primary/").substringBeforeLast('/', "")
                rawPath.isNotBlank() && rawPath.contains('/') -> rawPath.substringBeforeLast('/', "")
                else -> bucketName
            }.trim('/')
            return if (relPath.isNotBlank()) relPath else bucketName
        }
    }

    /**
     * 기기 내 모든 활성 사진 목록을 비동기 스캔합니다.
     */
    suspend fun scanAllPhotos(): AppResult<List<Photo>> = withContext(Dispatchers.IO) {
        runCatching {
            val photoList = mutableListOf<Photo>()
            val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            val cursor: Cursor? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val queryArgs = Bundle().apply {
                    putStringArray(
                        ContentResolver.QUERY_ARG_SORT_COLUMNS,
                        arrayOf(MediaStore.Images.Media.DATE_TAKEN, MediaStore.Images.Media._ID)
                    )
                    putInt(
                        ContentResolver.QUERY_ARG_SORT_DIRECTION,
                        ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                    )
                }
                contentResolver.query(collectionUri, PROJECTION, queryArgs, null)
            } else {
                val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media._ID} DESC"
                contentResolver.query(collectionUri, PROJECTION, null, null, sortOrder)
            }

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val bIdCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                val bNameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val dateCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val dateAddedCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val widthCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val mimeCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                @Suppress("DEPRECATION")
                val dataCol = it.getColumnIndex(MediaStore.Images.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    it.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else -1
                val favCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    it.getColumnIndex(MediaStore.Images.Media.IS_FAVORITE)
                } else -1

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collectionUri, id)
                    val name = it.getString(nameCol) ?: "IMG_$id"
                    val filePath = if (dataCol >= 0) it.getString(dataCol) ?: "" else ""
                    val rawRelPath = if (relPathCol >= 0) it.getString(relPathCol) ?: "" else ""
                    
                    val rawBucketId = it.getString(bIdCol)
                    val rawBucketName = it.getString(bNameCol)

                    // Bucket Name 폴백: MediaStore 컬럼이 null/Default일 때 디렉토리명으로 복원
                    val resolvedBucketName = when {
                        !rawBucketName.isNullOrBlank() && rawBucketName != "Default" -> rawBucketName
                        rawRelPath.isNotBlank() -> rawRelPath.trimEnd('/').substringAfterLast('/')
                        filePath.isNotBlank() -> {
                            val parent = java.io.File(filePath).parentFile?.name
                            if (!parent.isNullOrBlank()) parent else "사진"
                        }
                        else -> "사진"
                    }

                    val resolvedBucketId = rawBucketId ?: "bucket_${Integer.toHexString(resolvedBucketName.hashCode())}"

                    var dateTaken = it.getLong(dateCol)
                    val dateAdded = it.getLong(dateAddedCol)
                    if (dateTaken <= 0L) {
                        dateTaken = dateAdded * 1000L
                    }

                    val size = it.getLong(sizeCol)
                    val width = it.getInt(widthCol)
                    val height = it.getInt(heightCol)
                    val mime = it.getString(mimeCol) ?: "image/jpeg"

                    val isScreenshot = name.contains("screenshot", ignoreCase = true) ||
                            name.contains("스크린샷", ignoreCase = true) ||
                            resolvedBucketName.contains("screenshot", ignoreCase = true) ||
                            resolvedBucketName.contains("스크린샷", ignoreCase = true)

                    val isFavorite = if (favCol >= 0) {
                        it.getInt(favCol) == 1
                    } else false

                    photoList.add(
                        Photo(
                            id = id,
                            uri = uri,
                            filePath = filePath,
                            fileName = name,
                            bucketId = resolvedBucketId,
                            bucketName = resolvedBucketName,
                            sizeBytes = size,
                            width = width,
                            height = height,
                            mimeType = mime,
                            dateTakenEpochMs = dateTaken,
                            isScreenshot = isScreenshot,
                            isFavorite = isFavorite
                        )
                    )
                }
            }
            photoList
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }

    /**
     * 폴더(Bucket) 단위 목록 요약 스캔 (실제 사진 기반 100% 검출)
     */
    suspend fun scanFolders(cachedPhotos: List<Photo>? = null): AppResult<List<Folder>> = withContext(Dispatchers.IO) {
        val photos = if (cachedPhotos != null) {
            cachedPhotos
        } else {
            val photosResult = scanAllPhotos()
            if (photosResult is AppResult.Error) return@withContext photosResult
            (photosResult as AppResult.Success).data
        }
        val folderMap = photos.groupBy { getCanonicalFolderKey(it) }

        val folders = folderMap.map { (_, bucketPhotos) ->
            // 최다 빈도 bucketId를 대표 ID로 선정
            val primaryBucketId = bucketPhotos.groupBy { it.bucketId }
                .maxByOrNull { it.value.size }?.key ?: bucketPhotos.first().bucketId
            val first = bucketPhotos.first()
            val cleanRelPath = extractCleanRelativePath(first.filePath, first.bucketName)

            val resolvedName = first.bucketName.ifBlank {
                cleanRelPath.substringAfterLast('/').ifBlank { "기본 저장소" }
            }

            Folder(
                bucketId = primaryBucketId,
                bucketName = resolvedName,
                relativePath = cleanRelPath,
                photoCount = bucketPhotos.size,
                totalSizeBytes = bucketPhotos.sumOf { it.sizeBytes },
                coverPhotoUri = first.uri.toString()
            )
        }.sortedByDescending { it.photoCount }

        AppResult.Success(folders)
    }

    /**
     * Android 11+ (API 30+) Scoped Storage 시스템 휴지통 요청 IntentSenderRequest 생성
     */
    fun createTrashRequest(uris: List<Uri>, isTrash: Boolean = true): IntentSenderRequest? {
        if (uris.isEmpty()) return null

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createTrashRequest(contentResolver, uris, isTrash)
            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        } else {
            null
        }
    }

    /**
     * Android 11+ (API 30+) Scoped Storage 영구 삭제 요청 IntentSenderRequest 생성
     */
    fun createDeleteRequest(uris: List<Uri>): IntentSenderRequest? {
        if (uris.isEmpty()) return null

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        } else {
            null
        }
    }
}
