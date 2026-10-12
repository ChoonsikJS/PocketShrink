package com.pocketshrink.app.domain.repository

import android.net.Uri
import androidx.paging.PagingData
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.FolderCategoryTag
import com.pocketshrink.app.domain.model.Photo
import kotlinx.coroutines.flow.Flow

interface PhotoRepository {
    /**
     * 특정 폴더(또는 전체)의 사진 페이징 데이터 스트림
     */
    fun getPhotosPaging(bucketId: String? = null): Flow<PagingData<Photo>>

    /**
     * 스크린샷 모음 스트림
     */
    fun getScreenshots(): Flow<List<Photo>>

    /**
     * 최근 스크린샷 목록 (세션 단위 고속 로드 - 기본 300장)
     */
    suspend fun getRecentScreenshots(limit: Int = 300): List<Photo>

    /**
     * 사용자가 보관(Keep)한 사진 모음 스트림
     */
    fun getKeptPhotos(): Flow<List<Photo>>

    /**
     * 사용자가 즐겨찾기(Favorites)한 사진 모음 스트림
     */
    fun getFavoritePhotos(): Flow<List<Photo>>

    /**
     * 특정 폴더의 사진 목록 스트림 (bucketId 및 폴더명 폴백 지원)
     */
    fun getPhotosByBucket(bucketId: String, folderName: String? = null): Flow<List<Photo>>

    /**
     * 특정 폴더 내 사진 및 디스크 파일 동기화
     */
    suspend fun syncFolderPhotos(bucketId: String, folderName: String? = null): AppResult<Int>

    /**
     * 사진을 새 폴더/버킷으로 이동(지정)
     */
    suspend fun movePhotoToBucket(photoId: Long, newBucketId: String, newBucketName: String): AppResult<Unit>

    /**
     * 최근 활성 사진 목록 조회
     */
    suspend fun getRecentActivePhotos(limit: Int = 100): List<Photo>

    /**
     * 전체 활성 사진 스트림 (정리 허브용 - 보관된 사진 제외)
     */
    fun getAllActivePhotos(): Flow<List<Photo>>

    /**
     * 기기 내 모든 사진 스트림 (보관 여부 무관, 휴지통/아카이브 제외 전체 실측)
     */
    fun getAllPhotos(): Flow<List<Photo>>

    /**
     * 특정 날짜 범위의 활성 사진 목록 조회
     */
    suspend fun getActivePhotosInDateRange(startEpochMs: Long, endEpochMs: Long): List<Photo>

    /**
     * 전체 폴더 목록 스트림
     */
    fun getAllFolders(): Flow<List<Folder>>

    /**
     * 미디어스토어 및 로컬 스토리지 실시간 동기화 진행 상태 스트림
     */
    val syncProgress: kotlinx.coroutines.flow.StateFlow<com.pocketshrink.app.domain.model.SyncProgress>

    /**
     * 기기 미디어스토어 전체 스캔 및 Room 동기화
     */
    suspend fun syncMediaStore(): AppResult<Int>

    /**
     * 폴더의 카테고리 태그 갱신
     */
    suspend fun updateFolderCategory(bucketId: String, tag: FolderCategoryTag?): AppResult<Unit>

    /**
     * 삭제 대상 사진들의 휴지통 상태 갱신
     */
    suspend fun setTrashPending(photoIds: List<Long>, isPending: Boolean): AppResult<Unit>

    /**
     * 삭제 대기(휴지통 대기) 중인 사진 목록 조회
     */
    suspend fun getTrashPendingPhotos(): List<Photo>

    /**
     * 사진 영구 삭제 완료 처리
     */
    suspend fun confirmDeletion(photoIds: List<Long>): AppResult<Unit>

    /**
     * 특정 폴더의 최근 활성 사진 목록 조회 (스와이프 정리용)
     */
    suspend fun getRecentActivePhotosByBucket(bucketId: String, folderName: String? = null, limit: Int = 150): List<Photo>

    /**
     * 보관(Keep) 상태 갱신
     */
    suspend fun updatePhotoKeptStatus(photoIds: List<Long>, isKept: Boolean): AppResult<Unit>

    /**
     * 삭제 대기에서 제외(선택 취소)된 사진들을 안전 보관(Keep) 상태로 복원
     */
    suspend fun restoreFromTrash(photoIds: List<Long>): AppResult<Unit>

    /**
     * 폴더 및 내부 사진 영구 삭제 (보관된 아카이브가 있을 경우 backup으로 자동 안전 이동 후 아카이브 이름 목록 반환)
     */
    suspend fun deleteFolder(bucketId: String): AppResult<List<String>>

    /**
     * 폴더를 다른 폴더의 하위 폴더로 이동 (폴더 째로 이동)
     */
    suspend fun moveFolderAsSubfolder(sourceBucketId: String, targetBucketId: String): AppResult<Unit>

    /**
     * 폴더 내 사진을 대상 폴더로 전부 이동 후 기존 폴더 삭제
     */
    suspend fun mergeFolderPhotos(sourceBucketId: String, targetBucketId: String): AppResult<Unit>

    /**
     * 새 폴더 물리 디렉토리 생성 및 DB 등록
     */
    suspend fun createFolder(name: String, tag: FolderCategoryTag? = null): AppResult<Folder>

    /**
     * 빈 원본 폴더 디렉토리 및 Room DB 엔티티 정리(삭제)
     */
    suspend fun cleanupEmptyFolder(bucketId: String, folderName: String? = null): AppResult<Unit>
}
