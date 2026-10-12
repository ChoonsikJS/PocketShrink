package com.pocketshrink.app.feature.swipe

import android.net.Uri
import androidx.paging.PagingData
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.FolderCategoryTag
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.ArchiveLocationMode
import com.pocketshrink.app.domain.repository.PhotoRepository
import com.pocketshrink.app.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SwipeTrashReviewLogicTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakePhotoRepository: FakePhotoRepository
    private lateinit var fakeSettingsRepository: FakeSettingsRepository
    private lateinit var viewModel: SwipeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakePhotoRepository = FakePhotoRepository()
        fakeSettingsRepository = FakeSettingsRepository()
        viewModel = SwipeViewModel(fakePhotoRepository, fakeSettingsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ConfirmBatchDelete deletes selected photos and restores unselected photos to kept`() = runBlocking {
        val photo1 = createTestPhoto(1L, "photo1.jpg")
        val photo2 = createTestPhoto(2L, "photo2.jpg")
        val photo3 = createTestPhoto(3L, "photo3.jpg")

        // 1. 초기 사진 설정 및 휴지통으로 이동 시뮬레이션
        fakePhotoRepository.activePhotos = listOf(photo1, photo2, photo3)
        viewModel.setScreenshotMode(false)

        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo1))
        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo2))
        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo3))

        assertEquals(3, viewModel.uiState.value.trashedPhotos.size)

        // 2. 검토 시트에서 photo1, photo2만 선택하고 photo3은 선택 취소(체크 해제)한 상태로 삭제 확정
        val selectedIds = listOf(1L, 2L)
        viewModel.onEvent(SwipeUiEvent.ConfirmBatchDelete(selectedIds))

        // 3. 검증: 선택된 1L, 2L만 confirmDeletion 호출됨
        assertEquals(listOf(1L, 2L), fakePhotoRepository.deletedPhotoIds)

        // 4. 검증: 선택 해제된 3L은 restoreFromTrash 호출되어 안전하게 복원됨
        assertEquals(listOf(3L), fakePhotoRepository.restoredPhotoIds)

        // 5. 검증: ViewModel의 trashedPhotos는 비워지고, photo3은 keptPhotos로 안전 보존됨
        assertEquals(0, viewModel.uiState.value.trashedPhotos.size)
        assertTrue(viewModel.uiState.value.keptPhotos.any { it.id == 3L })
        assertFalse(viewModel.uiState.value.isReviewTrashSheetOpen)
    }

    @Test
    fun `CancelTrashForPhotos restores specified photos immediately and keeps remaining in trash`() = runBlocking {
        val photo1 = createTestPhoto(1L, "photo1.jpg")
        val photo2 = createTestPhoto(2L, "photo2.jpg")

        fakePhotoRepository.activePhotos = listOf(photo1, photo2)
        viewModel.setScreenshotMode(false)

        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo1))
        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo2))

        assertEquals(2, viewModel.uiState.value.trashedPhotos.size)

        // photo1만 삭제 취소(보관 복원)
        viewModel.onEvent(SwipeUiEvent.CancelTrashForPhotos(listOf(1L)))

        // 1L이 restoreFromTrash 호출됨
        assertEquals(listOf(1L), fakePhotoRepository.restoredPhotoIds)

        // trashedPhotos에는 photo2만 남음
        val remaining = viewModel.uiState.value.trashedPhotos
        assertEquals(1, remaining.size)
        assertEquals(2L, remaining.first().id)

        // photo1은 keptPhotos에 추가됨
        assertTrue(viewModel.uiState.value.keptPhotos.any { it.id == 1L })
        // 아직 남은 사진이 있으므로 시트는 열려있음
        assertTrue(viewModel.uiState.value.isReviewTrashSheetOpen)
    }

    @Test
    fun `Deselecting all and canceling trash restores all photos and closes sheet`() = runBlocking {
        val photo1 = createTestPhoto(1L, "photo1.jpg")
        val photo2 = createTestPhoto(2L, "photo2.jpg")

        fakePhotoRepository.activePhotos = listOf(photo1, photo2)
        viewModel.setScreenshotMode(false)

        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo1))
        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo2))

        // 전체 삭제 취소
        viewModel.onEvent(SwipeUiEvent.CancelTrashForPhotos(listOf(1L, 2L)))

        assertEquals(listOf(1L, 2L), fakePhotoRepository.restoredPhotoIds)
        assertEquals(0, viewModel.uiState.value.trashedPhotos.size)
        // 남은 사진이 없으므로 시트는 닫힘
        assertFalse(viewModel.uiState.value.isReviewTrashSheetOpen)
    }

    @Test
    fun `when current batch exhausted with trash photos, review sheet opens automatically`() = runBlocking {
        val photo1 = createTestPhoto(1L, "photo1.jpg")
        fakePhotoRepository.activePhotos = listOf(photo1)
        viewModel.setScreenshotMode(true)

        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo1))

        assertEquals(0, viewModel.uiState.value.photos.size)
        assertEquals(1, viewModel.uiState.value.trashedPhotos.size)
        assertTrue(viewModel.uiState.value.isReviewTrashSheetOpen)
    }

    @Test
    fun `when batch exhausted without trash photos, next batch is loaded`() = runBlocking {
        val photo1 = createTestPhoto(1L, "photo1.jpg")
        val photo2 = createTestPhoto(2L, "photo2.jpg")
        fakePhotoRepository.activePhotos = listOf(photo1)
        viewModel.setScreenshotMode(true)

        // Setup next batch in repository
        fakePhotoRepository.activePhotos = listOf(photo2)

        viewModel.onEvent(SwipeUiEvent.SwipeRight(photo1))

        assertEquals(listOf(photo2), viewModel.uiState.value.photos)
        assertFalse(viewModel.uiState.value.isReviewTrashSheetOpen)
    }

    @Test
    fun `fetchAndApplyPhotos restores persisted trash pending photos on initialization or reload`() = runBlocking {
        val trashedPhoto = createTestPhoto(99L, "trashed.jpg")
        fakePhotoRepository.trashPendingPhotos = listOf(trashedPhoto)
        fakePhotoRepository.activePhotos = listOf(createTestPhoto(100L, "active.jpg"))

        // Create new ViewModel instance to simulate opening / navigating back to Swipe screen
        val newViewModel = SwipeViewModel(fakePhotoRepository, fakeSettingsRepository)
        newViewModel.setScreenshotMode(false)

        // Trashed photos should be restored from repository into uiState
        assertTrue(newViewModel.uiState.value.trashedPhotos.any { it.id == 99L })
        assertEquals(1, newViewModel.uiState.value.trashedPhotos.size)
        // Active photo should be in photos list
        assertTrue(newViewModel.uiState.value.photos.any { it.id == 100L })
    }

    @Test
    fun `swipe during in-flight background reload does not resurrect the swiped card`() = runBlocking {
        val photo1 = createTestPhoto(1L, "photo1.jpg")
        val photo2 = createTestPhoto(2L, "photo2.jpg")
        fakePhotoRepository.activePhotos = listOf(photo1, photo2)
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        fakePhotoRepository.reloadQueryGate = gate

        viewModel.setScreenshotMode(false)

        // 동기화 후 재로드 쿼리가 진행 중인 시점까지 대기
        kotlinx.coroutines.withTimeout(2_000) {
            while (fakePhotoRepository.trashQueryCount < 2) kotlinx.coroutines.delay(10)
        }
        // 쿼리 진행 중에 사용자가 스와이프
        viewModel.onEvent(SwipeUiEvent.SwipeLeft(photo1))
        // 쿼리 완료 → 재로드 결과 반영
        gate.complete(Unit)
        kotlinx.coroutines.delay(100)

        assertEquals(listOf(photo2), viewModel.uiState.value.photos)
        assertEquals(1, viewModel.uiState.value.trashedPhotos.size)
    }

    private fun createTestPhoto(id: Long, name: String): Photo {
        val testUri = android.net.TestUri("content://media/external/images/media/$id")

        return Photo(
            id = id,
            uri = testUri,
            fileName = name,
            bucketId = "bucket_1",
            bucketName = "Camera",
            dateTakenEpochMs = 1700000000000L,
            sizeBytes = 1024L * 1024L,
            width = 1080,
            height = 1920,
            mimeType = "image/jpeg"
        )
    }

    private class FakePhotoRepository : PhotoRepository {
        var activePhotos: List<Photo> = emptyList()
        var trashPendingPhotos: List<Photo> = emptyList()
        val deletedPhotoIds = mutableListOf<Long>()
        val restoredPhotoIds = mutableListOf<Long>()

        override val syncProgress: kotlinx.coroutines.flow.StateFlow<com.pocketshrink.app.domain.model.SyncProgress> =
            kotlinx.coroutines.flow.MutableStateFlow(com.pocketshrink.app.domain.model.SyncProgress.Idle)

        var trashQueryCount = 0
        var reloadQueryGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
        override suspend fun getTrashPendingPhotos(): List<Photo> {
            trashQueryCount++
            if (trashQueryCount >= 2) {
                reloadQueryGate?.await()
            }
            return trashPendingPhotos
        }

        override fun getPhotosPaging(bucketId: String?): Flow<PagingData<Photo>> = emptyFlow()
        override fun getScreenshots(): Flow<List<Photo>> = flowOf(emptyList())
        override suspend fun getRecentScreenshots(limit: Int): List<Photo> = activePhotos
        override fun getKeptPhotos(): Flow<List<Photo>> = flowOf(emptyList())
        override fun getFavoritePhotos(): Flow<List<Photo>> = flowOf(emptyList())
        override fun getPhotosByBucket(bucketId: String, folderName: String?): Flow<List<Photo>> = flowOf(emptyList())
        override suspend fun syncFolderPhotos(bucketId: String, folderName: String?): AppResult<Int> = AppResult.Success(0)
        override suspend fun movePhotoToBucket(photoId: Long, newBucketId: String, newBucketName: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun getRecentActivePhotos(limit: Int): List<Photo> = activePhotos
        override fun getAllActivePhotos(): Flow<List<Photo>> = flowOf(activePhotos)
        override fun getAllPhotos(): Flow<List<Photo>> = flowOf(activePhotos)
        override suspend fun getActivePhotosInDateRange(startEpochMs: Long, endEpochMs: Long): List<Photo> = emptyList()
        override fun getAllFolders(): Flow<List<Folder>> = flowOf(emptyList())
        var syncGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
        override suspend fun syncMediaStore(): AppResult<Int> {
            syncGate?.await()
            return AppResult.Success(0)
        }
        override suspend fun updateFolderCategory(bucketId: String, tag: FolderCategoryTag?): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun setTrashPending(photoIds: List<Long>, isPending: Boolean): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun confirmDeletion(photoIds: List<Long>): AppResult<Unit> {
            deletedPhotoIds.addAll(photoIds)
            return AppResult.Success(Unit)
        }

        override suspend fun getRecentActivePhotosByBucket(bucketId: String, folderName: String?, limit: Int): List<Photo> = emptyList()
        override suspend fun updatePhotoKeptStatus(photoIds: List<Long>, isKept: Boolean): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun restoreFromTrash(photoIds: List<Long>): AppResult<Unit> {
            restoredPhotoIds.addAll(photoIds)
            return AppResult.Success(Unit)
        }

        override suspend fun deleteFolder(bucketId: String): AppResult<List<String>> = AppResult.Success(emptyList())
        override suspend fun moveFolderAsSubfolder(sourceBucketId: String, targetBucketId: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun mergeFolderPhotos(sourceBucketId: String, targetBucketId: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun createFolder(name: String, tag: FolderCategoryTag?): AppResult<Folder> =
            AppResult.Success(Folder("test", name, "Pictures/$name", 0, 0L, null))
        override suspend fun cleanupEmptyFolder(bucketId: String, folderName: String?): AppResult<Unit> = AppResult.Success(Unit)
    }

    private class FakeSettingsRepository : SettingsRepository {
        override val showHiddenFolders: kotlinx.coroutines.flow.StateFlow<Boolean> = MutableStateFlow(false)
        override val archiveLocationMode: kotlinx.coroutines.flow.StateFlow<ArchiveLocationMode> = MutableStateFlow(ArchiveLocationMode.IN_FOLDER)
        override val excludedBucketIds: kotlinx.coroutines.flow.StateFlow<Set<String>> = MutableStateFlow(emptySet())

        override suspend fun setShowHiddenFolders(show: Boolean) {}
        override suspend fun setArchiveLocationMode(mode: ArchiveLocationMode) {}
        override suspend fun setExcludedBucketIds(bucketIds: Set<String>) {}
        override suspend fun toggleExcludeBucket(bucketId: String) {}
    }
}
