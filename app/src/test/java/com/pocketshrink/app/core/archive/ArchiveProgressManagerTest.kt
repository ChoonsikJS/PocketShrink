package com.pocketshrink.app.core.archive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ArchiveProgressManagerTest {

    private class FakeArchiveNotificationHandler : ArchiveNotificationHandler {
        var lastFolderName: String? = null
        var lastCurrent: Int = -1
        var lastTotal: Int = -1
        var lastPercentage: Float = -1f
        var lastFileName: String? = null
        var completedArchiveName: String? = null
        var completedSavedBytes: Long = -1L
        var failedArchiveName: String? = null
        var isCancelled: Boolean = false

        override fun updateProgress(
            folderName: String,
            current: Int,
            total: Int,
            percentage: Float,
            currentFileName: String
        ) {
            lastFolderName = folderName
            lastCurrent = current
            lastTotal = total
            lastPercentage = percentage
            lastFileName = currentFileName
        }

        override fun showCompleted(archiveName: String, savedBytes: Long) {
            completedArchiveName = archiveName
            completedSavedBytes = savedBytes
        }

        override fun showFailed(archiveName: String, errorMessage: String) {
            failedArchiveName = archiveName
        }

        override fun cancel() {
            isCancelled = true
        }
    }

    private lateinit var fakeNotificationHandler: FakeArchiveNotificationHandler
    private lateinit var progressManager: ArchiveProgressManager

    @Before
    fun setup() {
        fakeNotificationHandler = FakeArchiveNotificationHandler()
        progressManager = ArchiveProgressManager(fakeNotificationHandler)
    }

    @Test
    fun `initial state is idle and not compressing`() {
        val state = progressManager.progressState.value
        assertFalse(state.isCompressing)
        assertEquals(0f, state.progressPercentage, 0.001f)
        assertEquals(0, state.currentCount)
        assertEquals(0, state.totalCount)
        assertFalse(state.isMinimized)
    }

    @Test
    fun `startCompression initializes active state with target metadata`() {
        progressManager.startCompression("Trip2024", 50)

        val state = progressManager.progressState.value
        assertTrue(state.isCompressing)
        assertEquals("Trip2024", state.targetFolderName)
        assertEquals(50, state.totalCount)
        assertEquals(0, state.currentCount)
        assertEquals(0f, state.progressPercentage, 0.001f)
        assertFalse(state.isMinimized)
    }

    @Test
    fun `updateProgress updates count, percentage, and current filename correctly`() {
        progressManager.startCompression("Trip2024", 50)
        progressManager.updateProgress(
            current = 25,
            total = 50,
            fileName = "IMG_0025.jpg",
            percentage = 0.5f
        )

        val state = progressManager.progressState.value
        assertTrue(state.isCompressing)
        assertEquals(25, state.currentCount)
        assertEquals(50, state.totalCount)
        assertEquals("IMG_0025.jpg", state.currentFileName)
        assertEquals(0.5f, state.progressPercentage, 0.001f)
    }

    @Test
    fun `setMinimized toggles background mini bar mode`() {
        progressManager.startCompression("Trip2024", 50)
        progressManager.setMinimized(true)
        assertTrue(progressManager.progressState.value.isMinimized)

        progressManager.setMinimized(false)
        assertFalse(progressManager.progressState.value.isMinimized)
    }

    @Test
    fun `finishCompression records completion and saved bytes and restores state`() {
        progressManager.startCompression("Trip2024", 50)
        progressManager.finishCompression("Trip2024_archive.zip", 1024L * 1024L * 50L)

        val state = progressManager.progressState.value
        assertFalse(state.isCompressing)
        assertEquals(1f, state.progressPercentage, 0.001f)
        assertEquals("Trip2024_archive.zip", state.completedArchiveName)
        assertEquals(52428800L, state.savedBytes)
        assertFalse(state.isMinimized)
    }

    @Test
    fun `reset restores initial state completely`() {
        progressManager.startCompression("Trip2024", 50)
        progressManager.updateProgress(25, 50, "IMG_0025.jpg", 0.5f)
        progressManager.finishCompression("Trip2024_archive.zip", 52428800L)

        progressManager.reset()

        val state = progressManager.progressState.value
        assertFalse(state.isCompressing)
        assertEquals(0f, state.progressPercentage, 0.001f)
        assertEquals("", state.currentFileName)
        assertEquals(0, state.currentCount)
        assertEquals(0, state.totalCount)
        assertEquals("", state.targetFolderName)
        assertFalse(state.isMinimized)
        assertEquals(null, state.completedArchiveName)
        assertEquals(0L, state.savedBytes)
    }

    @Test
    fun `compression lifecycle delegates events to notification handler`() {
        progressManager.startCompression("Trip2024", 50)
        assertEquals("Trip2024", fakeNotificationHandler.lastFolderName)
        assertEquals(0, fakeNotificationHandler.lastCurrent)
        assertEquals(50, fakeNotificationHandler.lastTotal)

        progressManager.updateProgress(25, 50, "IMG_0025.jpg", 0.5f)
        assertEquals(25, fakeNotificationHandler.lastCurrent)
        assertEquals("IMG_0025.jpg", fakeNotificationHandler.lastFileName)

        progressManager.finishCompression("Trip2024_archive.zip", 52428800L)
        assertEquals("Trip2024_archive.zip", fakeNotificationHandler.completedArchiveName)
        assertEquals(52428800L, fakeNotificationHandler.completedSavedBytes)

        progressManager.reset()
        assertTrue(fakeNotificationHandler.isCancelled)
    }
}
