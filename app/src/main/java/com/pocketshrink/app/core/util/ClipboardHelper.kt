package com.pocketshrink.app.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.pocketshrink.app.core.common.result.AppException
import com.pocketshrink.app.core.common.result.AppResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 📋 안드로이드 시스템 클립보드 이미지 복사 헬퍼
 * - AndroidX FileProvider를 통해 표준 content:// URI 발급 및 FLAG_GRANT_READ_URI_PERMISSION 자동 위임
 * - ClipData.newUri(contentResolver, ...)를 통해 타사 SNS(카카오톡, 인스타그램 등) 및 키보드(Gboard, 삼성 키보드) 완벽 연동
 * - cacheDir 내 24시간 초과 임시 파일 자동 청소
 */
@Singleton
class ClipboardHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val clipboardManager: ClipboardManager by lazy {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    suspend fun copyImageToClipboard(
        cacheFile: File,
        label: String = "Image"
    ): AppResult<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. 오래된 클립보드 캐시 파일 자동 청소 (24시간 초과 파일)
            cleanOldCacheFiles()

            // 2. FileProvider를 이용해 외부 앱 접근 가능한 content:// URI 생성
            val authority = "${context.packageName}.fileprovider"
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                authority,
                cacheFile
            )

            // 3. ContentResolver를 거쳐 ClipData 생성 (시스템이 MIME 타입을 정확히 인지하고 타사 앱에 임시 읽기 권한 위임)
            val clipData = ClipData.newUri(context.contentResolver, label, contentUri)

            // 4. 시스템 클립보드에 데이터 등록 (UI 스레드 안전성 보장)
            withContext(Dispatchers.Main) {
                clipboardManager.setPrimaryClip(clipData)
            }

            contentUri
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }

    suspend fun copyPhotoToClipboard(
        photo: com.pocketshrink.app.domain.model.Photo,
        label: String = "Image"
    ): AppResult<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val cachePath = File(context.cacheDir, "images").apply { if (!exists()) mkdirs() }
            val sourceFile = File(photo.filePath)
            val extension = if (photo.fileName.contains(".")) photo.fileName.substringAfterLast(".").lowercase() else "png"
            val targetName = "${System.currentTimeMillis()}_${photo.fileName.substringBeforeLast(".")}.$extension"
            val cacheFile = File(cachePath, targetName)

            if (sourceFile.exists()) {
                sourceFile.copyTo(cacheFile, overwrite = true)
            } else {
                context.contentResolver.openInputStream(photo.uri)?.use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("사진 파일을 읽을 수 없습니다.")
            }

            when (val res = copyImageToClipboard(cacheFile, label)) {
                is AppResult.Success -> res.data
                is AppResult.Error -> throw res.exception
                else -> throw IllegalStateException("클립보드 복사 실패")
            }
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }

    suspend fun copyUriToClipboard(
        uri: Uri,
        fileName: String = "photo_${System.currentTimeMillis()}.png",
        label: String = "Image"
    ): AppResult<Uri> = copyUri(context, uri, fileName, label)

    private fun cleanOldCacheFiles(maxAgeMs: Long = 24 * 60 * 60 * 1000L) {
        cleanOldCacheFilesInDir(File(context.cacheDir, "images"), maxAgeMs)
        cleanOldCacheFilesInDir(File(context.cacheDir, "clipboard"), maxAgeMs)
    }

    companion object {
        fun cleanOldCacheFilesInDir(clipDir: File, maxAgeMs: Long = 24 * 60 * 60 * 1000L) {
            runCatching {
                if (clipDir.exists() && clipDir.isDirectory) {
                    val threshold = System.currentTimeMillis() - maxAgeMs
                    clipDir.listFiles()?.forEach { file ->
                        if (file.isFile && file.lastModified() < threshold) {
                            file.delete()
                        }
                    }
                }
            }
        }

        suspend fun copyUri(
            context: Context,
            uri: Uri,
            fileName: String = "photo_${System.currentTimeMillis()}.png",
            label: String = "Image"
        ): AppResult<Uri> = withContext(Dispatchers.IO) {
            runCatching {
                val cachePath = File(context.cacheDir, "images").apply { if (!exists()) mkdirs() }
                cleanOldCacheFilesInDir(cachePath)
                cleanOldCacheFilesInDir(File(context.cacheDir, "clipboard"))

                val extension = if (fileName.contains(".")) fileName.substringAfterLast(".").lowercase() else "png"
                val targetName = "${System.currentTimeMillis()}_${fileName.substringBeforeLast(".")}.$extension"
                val cacheFile = File(cachePath, targetName)

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("사진 파일을 읽을 수 없습니다.")

                val authority = "${context.packageName}.fileprovider"
                val contentUri: Uri = FileProvider.getUriForFile(
                    context,
                    authority,
                    cacheFile
                )

                val clipData = ClipData.newUri(context.contentResolver, label, contentUri)

                withContext(Dispatchers.Main) {
                    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboardManager.setPrimaryClip(clipData)
                }

                contentUri
            }.fold(
                onSuccess = { AppResult.Success(it) },
                onFailure = { AppResult.Error(AppException.GeneralException(it)) }
            )
        }

        suspend fun copyBitmap(
            context: Context,
            bitmap: Bitmap,
            label: String = "Image"
        ): AppResult<Uri> = withContext(Dispatchers.IO) {
            runCatching {
                // 1. 이미지 파일을 내부 캐시 디렉터리에 PNG 포맷으로 저장 (인스타그램, 카톡 등 연동성 최적화)
                val cachePath = File(context.cacheDir, "images").apply { if (!exists()) mkdirs() }
                cleanOldCacheFilesInDir(cachePath)
                cleanOldCacheFilesInDir(File(context.cacheDir, "clipboard"))

                val targetName = "${System.currentTimeMillis()}_copied_image.png"
                val cacheFile = File(cachePath, targetName)

                FileOutputStream(cacheFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }

                // 2. FileProvider를 이용해 외부 앱 접근 가능한 content:// URI 생성
                val authority = "${context.packageName}.fileprovider"
                val contentUri: Uri = FileProvider.getUriForFile(
                    context,
                    authority,
                    cacheFile
                )

                // 3. ClipboardManager 획득 및 ContentResolver를 통한 ClipData 생성
                val clipData = ClipData.newUri(context.contentResolver, label, contentUri)

                // 4. 시스템 클립보드에 데이터 등록
                withContext(Dispatchers.Main) {
                    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboardManager.setPrimaryClip(clipData)
                }

                contentUri
            }.fold(
                onSuccess = { AppResult.Success(it) },
                onFailure = { AppResult.Error(AppException.GeneralException(it)) }
            )
        }
    }
}
