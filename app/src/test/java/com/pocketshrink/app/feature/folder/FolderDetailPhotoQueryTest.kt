package com.pocketshrink.app.feature.folder

import com.pocketshrink.app.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URLDecoder
import java.net.URLEncoder

class FolderDetailPhotoQueryTest {

    @Test
    fun `FolderDetail route creates safe URL encoded parameters with Korean and special characters`() {
        val rawBucketId = "media_123456"
        val rawFolderName = "내 여행 사진 #1"

        val route = Screen.FolderDetail.createRoute(rawBucketId, rawFolderName)
        val expectedFolderNameEncoded = URLEncoder.encode(rawFolderName, "UTF-8")
        assertEquals("folder_detail/media_123456?folderName=$expectedFolderNameEncoded", route)

        // Decoded back
        val extractedArg = route.substringAfter("folderName=")
        val decoded = URLDecoder.decode(extractedArg, "UTF-8")
        assertEquals(rawFolderName, decoded)
    }

    @Test
    fun `FolderSwipeCleanup route creates safe URL encoded parameters`() {
        val rawBucketId = "-172938192"
        val rawFolderName = "카메라 / 스크린샷"

        val route = Screen.FolderSwipeCleanup.createRoute(rawBucketId, rawFolderName)
        val expectedBucketIdEncoded = URLEncoder.encode(rawBucketId, "UTF-8")
        val expectedFolderNameEncoded = URLEncoder.encode(rawFolderName, "UTF-8")
        assertEquals("folder_swipe_cleanup/$expectedBucketIdEncoded?folderName=$expectedFolderNameEncoded", route)

        val decodedName = URLDecoder.decode(route.substringAfter("folderName="), "UTF-8")
        assertEquals(rawFolderName, decodedName)
    }
}
