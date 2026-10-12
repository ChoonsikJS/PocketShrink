package com.pocketshrink.app.domain.repository

import android.net.Uri
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.ArchiveItem
import com.pocketshrink.app.domain.model.Photo
import kotlinx.coroutines.flow.Flow
import java.io.InputStream

interface ArchiveRepository {
    /**
     * 전체 아카이브 목록 스트림
     */
    fun getAllArchives(): Flow<List<Archive>>

    /**
     * 특정 폴더에 속한 아카이브 목록 스트림 (폴더명 폴백 지원)
     */
    fun getArchivesByFolder(bucketId: String, folderName: String? = null): Flow<List<Archive>>

    /**
     * 아카이브 내부 파일 엔트리 목록 스트림
     */
    fun getArchiveItems(archiveId: String): Flow<List<ArchiveItem>>

    /**
     * 누적 절감 용량 바이트 스트림
     */
    fun getTotalSavedBytes(): Flow<Long>

    /**
     * 특정 아카이브 단건 조회
     */
    suspend fun getArchiveById(archiveId: String): Archive?

    /**
     * 사진들을 원본 폴더 내 ZIP 아카이브로 압축 실행
     */
    suspend fun compressFolderPhotos(
        bucketId: String,
        targetPhotos: List<Photo>,
        compressionLevel: Int,
        isSmartCompression: Boolean = false,
        customArchiveName: String? = null,
        onProgress: (percentage: Float, currentFile: String) -> Unit
    ): AppResult<Archive>

    /**
     * 기존 아카이브에 사진들을 추가 병합 (기존 내용 100% 보존)
     */
    suspend fun mergePhotosToArchive(
        archiveId: String,
        targetPhotos: List<Photo>,
        compressionLevel: Int,
        isSmartCompression: Boolean = false,
        onProgress: (percentage: Float, currentFile: String) -> Unit
    ): AppResult<Archive>

    /**
     * 아카이브 내부 사진 썸네일 비트맵 스트리밍 디코딩
     */
    suspend fun getEntryThumbnailBitmap(
        archivePath: String,
        entryName: String,
        reqWidth: Int = 400,
        reqHeight: Int = 400
    ): AppResult<android.graphics.Bitmap>

    /**
     * 아카이브 내부 특정 사진들을 갤러리로 복원
     */
    suspend fun restoreArchivePhotos(
        archiveId: String,
        entryNames: List<String>,
        targetBucketName: String
    ): AppResult<List<Uri>>

    /**
     * 아카이브 내부 특정 엔트리의 InputStream 읽기 (썸네일 로딩용)
     */
    suspend fun getEntryInputStream(archivePath: String, entryName: String): AppResult<InputStream>

    /**
     * 아카이브 삭제
     */
    suspend fun deleteArchive(archiveId: String): AppResult<Unit>

    /**
     * 아카이브 내부 사진을 클립보드 공유용 임시 캐시 파일로 무손실 추출 (원본 ZIP 불변)
     */
    suspend fun extractEntryToCache(archivePath: String, entryName: String): AppResult<java.io.File>

    /**
     * 생성된 ZIP 아카이브를 팟샤 전용 보관함(PocketShrink/Archives)으로 이동하고 DB 갱신
     */
    suspend fun moveArchiveToDedicatedFolder(archiveId: String): AppResult<Archive>

    /**
     * 외부 저장소(전용 보관함 및 레거시 디렉터리)의 아카이브들을 스캔하여 Room DB와 동기화/복원
     */
    suspend fun syncArchives(): AppResult<com.pocketshrink.app.core.archive.ArchiveReconciliationEngine.ReconciliationResult>
}
