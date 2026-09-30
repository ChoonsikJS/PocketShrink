package com.pocketshrink.app.core.util

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * 📋 시스템 클립보드 이미지 제공용 전용 ContentProvider
 * - android:exported="true"로 동작하여 시스템 UI(미리보기 팝업), 키보드(Gboard),
 *   외부 앱(카카오톡, 메모장, 슬랙 등)에서 일시적인 읽기 권한 상속 문제 없이
 *   임시 캐시 사진을 즉시 열람/붙여넣기할 수 있도록 지원합니다.
 * - 경로 탈출(Path Traversal) 공격을 엄격히 방지하여 cacheDir/clipboard/ 내부 파일만 읽기 전용("r")으로 제공합니다.
 */
class ClipboardImageProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        if (mode != "r") {
            throw SecurityException("ClipboardImageProvider는 읽기 전용(mode='r')만 지원합니다.")
        }
        val currentContext = context ?: throw IllegalStateException("Context is null")
        val clipboardDir = File(currentContext.cacheDir, "clipboard").canonicalFile

        val fileName = uri.lastPathSegment ?: throw FileNotFoundException("잘못된 파일 URI입니다: $uri")
        val requestedFile = File(clipboardDir, fileName).canonicalFile

        // 🛡️ Path Traversal 방지 검증
        if (!requestedFile.path.startsWith(clipboardDir.path)) {
            throw SecurityException("접근이 거부되었습니다: 허용되지 않은 디렉터리 경로")
        }

        if (!requestedFile.exists()) {
            throw FileNotFoundException("클립보드 캐시 파일을 찾을 수 없습니다: $fileName")
        }

        return ParcelFileDescriptor.open(requestedFile, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String {
        val extension = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()
        return when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            else -> "image/jpeg"
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
