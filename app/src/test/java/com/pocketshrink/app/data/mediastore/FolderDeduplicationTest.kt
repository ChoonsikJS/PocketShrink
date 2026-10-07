package com.pocketshrink.app.data.mediastore

import android.content.Context
import android.net.TestUri
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.Photo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import android.content.ContextWrapper

class FolderDeduplicationTest {

    private class FakeContext : ContextWrapper(null)

    private lateinit var scanner: MediaStoreScanner

    @Before
    fun setUp() {
        scanner = MediaStoreScanner(FakeContext())
    }

    private fun createPhoto(
        id: Long,
        bucketId: String,
        bucketName: String,
        filePath: String,
        sizeBytes: Long = 1000L
    ): Photo {
        return Photo(
            id = id,
            uri = TestUri("content://media/external/images/media/$id"),
            filePath = filePath,
            fileName = filePath.substringAfterLast('/'),
            bucketId = bucketId,
            bucketName = bucketName,
            sizeBytes = sizeBytes,
            width = 1080,
            height = 1920,
            mimeType = "image/jpeg",
            dateTakenEpochMs = 1700000000000L + id
        )
    }

    @Test
    fun `getCanonicalFolderKey normalizes various android storage path prefixes to identical key`() {
        val photo1 = createPhoto(1L, "101", "Camera", "/storage/emulated/0/DCIM/Camera/IMG_001.jpg")
        val photo2 = createPhoto(2L, "102", "Camera", "/sdcard/DCIM/Camera/IMG_002.jpg")
        val photo3 = createPhoto(3L, "103", "Camera", "/storage/self/primary/DCIM/Camera/IMG_003.jpg")
        val photo4 = createPhoto(4L, "104", "Camera", "DCIM/Camera/IMG_004.jpg")

        val key1 = MediaStoreScanner.getCanonicalFolderKey(photo1)
        val key2 = MediaStoreScanner.getCanonicalFolderKey(photo2)
        val key3 = MediaStoreScanner.getCanonicalFolderKey(photo3)
        val key4 = MediaStoreScanner.getCanonicalFolderKey(photo4)

        assertEquals("dcim/camera", key1)
        assertEquals("dcim/camera", key2)
        assertEquals("dcim/camera", key3)
        assertEquals("dcim/camera", key4)
    }

    @Test
    fun `extractCleanRelativePath strips virtual mount prefix and returns clean relative path`() {
        val rel1 = MediaStoreScanner.extractCleanRelativePath("/storage/emulated/0/DCIM/Camera/IMG_001.jpg", "Camera")
        val rel2 = MediaStoreScanner.extractCleanRelativePath("/sdcard/Pictures/Screenshots/shot.png", "Screenshots")
        val rel3 = MediaStoreScanner.extractCleanRelativePath("/storage/self/primary/Download/test.jpg", "Download")

        assertEquals("DCIM/Camera", rel1)
        assertEquals("Pictures/Screenshots", rel2)
        assertEquals("Download", rel3)
    }

    @Test
    fun `scanFolders merges fragmented bucketIds of the same physical folder into single representative folder`() = runBlocking {
        // 동일 DCIM/Camera 폴더이지만 안드로이드 MediaStore 버킷 ID가 3개로 파편화된 사진 4장
        val photos = listOf(
            createPhoto(1L, "bucket_emulated", "Camera", "/storage/emulated/0/DCIM/Camera/IMG_001.jpg", sizeBytes = 1000L),
            createPhoto(2L, "bucket_emulated", "Camera", "/storage/emulated/0/DCIM/Camera/IMG_002.jpg", sizeBytes = 1500L),
            createPhoto(3L, "bucket_sdcard", "Camera", "/sdcard/DCIM/Camera/IMG_003.jpg", sizeBytes = 2000L),
            createPhoto(4L, "bucket_self", "Camera", "/storage/self/primary/DCIM/Camera/IMG_004.jpg", sizeBytes = 2500L)
        )

        val result = scanner.scanFolders(photos)
        assertTrue(result is AppResult.Success)

        val folders = (result as AppResult.Success).data
        // 3개가 아닌 정확히 1개의 폴더로 병합되어야 함
        assertEquals(1, folders.size)

        val folder = folders.first()
        // 최다 빈도 bucket_emulated 가 대표 ID로 선정
        assertEquals("bucket_emulated", folder.bucketId)
        assertEquals("Camera", folder.bucketName)
        assertEquals("DCIM/Camera", folder.relativePath)
        // 4장 모두 합산
        assertEquals(4, folder.photoCount)
        // 총 용량 1000 + 1500 + 2000 + 2500 = 7000L
        assertEquals(7000L, folder.totalSizeBytes)
    }

    @Test
    fun `scanFolders correctly keeps distinct folders separated`() = runBlocking {
        val photos = listOf(
            createPhoto(1L, "bucket_camera", "Camera", "/storage/emulated/0/DCIM/Camera/IMG_001.jpg", sizeBytes = 1000L),
            createPhoto(2L, "bucket_screenshot", "Screenshots", "/storage/emulated/0/Pictures/Screenshots/shot.png", sizeBytes = 2000L)
        )

        val result = scanner.scanFolders(photos)
        assertTrue(result is AppResult.Success)

        val folders = (result as AppResult.Success).data
        assertEquals(2, folders.size)
        assertTrue(folders.any { it.bucketName == "Camera" && it.relativePath == "DCIM/Camera" })
        assertTrue(folders.any { it.bucketName == "Screenshots" && it.relativePath == "Pictures/Screenshots" })
    }

    @Test
    fun `distinctBy removes duplicate folder entries having same name and relativePath`() {
        val duplicateFolders = listOf(
            Folder(bucketId = "bucket_1", bucketName = "Camera", relativePath = "DCIM/Camera", photoCount = 10, totalSizeBytes = 1000L, coverPhotoUri = null),
            Folder(bucketId = "bucket_2", bucketName = "Camera", relativePath = "DCIM/Camera", photoCount = 10, totalSizeBytes = 1000L, coverPhotoUri = null),
            Folder(bucketId = "bucket_3", bucketName = "Screenshots", relativePath = "Pictures/Screenshots", photoCount = 5, totalSizeBytes = 500L, coverPhotoUri = null)
        )

        val deduped = duplicateFolders.distinctBy {
            "${it.name.lowercase().trim()}_${it.relativePath.lowercase().trim('/')}"
        }

        assertEquals(2, deduped.size)
        assertEquals(listOf("bucket_1", "bucket_3"), deduped.map { it.bucketId })
    }
}
