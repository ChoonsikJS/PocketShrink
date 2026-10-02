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
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 📋 안드로이드 시스템 클립보드 이미지 복사 헬퍼
 * - FileProvider를 통해 content:// URI 발급 및 읽기 권한 상속
 * - cacheDir/clipboard/ 내 24시간 초과 임시 파일 자동 청소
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
        label: String = "PocketShrink_Photo"
    ): AppResult<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. 오래된 클립보드 캐시 파일 자동 청소 (24시간 초과 파일)
            cleanOldCacheFiles()

            // 2. ClipboardImageProvider를 통한 범용 content:// URI 발급
            val authority = "${context.packageName}.clipboardprovider"
            val contentUri: Uri = Uri.parse("content://$authority/${cacheFile.name}")

            // 3. 정확한 MIME 타입 지정 및 ClipData 생성
            val mimeType = when (cacheFile.extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/jpeg"
            }
            val clipData = ClipData(
                label,
                arrayOf(mimeType, "image/*"),
                ClipData.Item(contentUri)
            )

            // 4. 시스템 클립보드에 등록 (UI 스레드 안전성 보장)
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
        label: String = "PocketShrink_Photo"
    ): AppResult<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val clipDir = File(context.cacheDir, "clipboard").apply { if (!exists()) mkdirs() }
            val sourceFile = File(photo.filePath)
            val extension = if (photo.fileName.contains(".")) photo.fileName.substringAfterLast(".") else "jpg"
            val targetName = "${System.currentTimeMillis()}_${photo.fileName.substringBeforeLast(".")}.$extension"
            val cacheFile = File(clipDir, targetName)

            if (sourceFile.exists()) {
                sourceFile.copyTo(cacheFile, overwrite = true)
            } else {
                context.contentResolver.openInputStream(photo.uri)?.use { input ->
                    cacheFile.outputStream().use { output ->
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
        fileName: String = "photo_${System.currentTimeMillis()}.jpg",
        label: String = "PocketShrink_Photo"
    ): AppResult<Uri> = copyUri(context, uri, fileName, label)

    private fun cleanOldCacheFiles(maxAgeMs: Long = 24 * 60 * 60 * 1000L) {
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
            fileName: String = "photo_${System.currentTimeMillis()}.jpg",
            label: String = "PocketShrink_Photo"
        ): AppResult<Uri> = withContext(Dispatchers.IO) {
            runCatching {
                val clipDir = File(context.cacheDir, "clipboard").apply { if (!exists()) mkdirs() }
                cleanOldCacheFilesInDir(clipDir)

                val extension = if (fileName.contains(".")) fileName.substringAfterLast(".") else "jpg"
                val targetName = "${System.currentTimeMillis()}_${fileName.substringBeforeLast(".")}.$extension"
                val cacheFile = File(clipDir, targetName)

                context.contentResolver.openInputStream(uri)?.use { input ->
                    cacheFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("사진 파일을 읽을 수 없습니다.")

                val authority = "${context.packageName}.clipboardprovider"
                val contentUri: Uri = Uri.parse("content://$authority/${cacheFile.name}")

                val mimeType = when (cacheFile.extension.lowercase()) {
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    else -> "image/jpeg"
                }
                val clipData = ClipData(
                    label,
                    arrayOf(mimeType, "image/*"),
                    ClipData.Item(contentUri)
                )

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
            label: String = "PocketShrink_Photo"
        ): AppResult<Uri> = withContext(Dispatchers.IO) {
            runCatching {
                val clipDir = File(context.cacheDir, "clipboard").apply { if (!exists()) mkdirs() }
                cleanOldCacheFilesInDir(clipDir)

                val targetName = "${System.currentTimeMillis()}_preview.jpg"
                val cacheFile = File(clipDir, targetName)

                cacheFile.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }

                val authority = "${context.packageName}.clipboardprovider"
                val contentUri: Uri = Uri.parse("content://$authority/${cacheFile.name}")

                val clipData = ClipData(
                    label,
                    arrayOf("image/jpeg", "image/*"),
                    ClipData.Item(contentUri)
                )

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
