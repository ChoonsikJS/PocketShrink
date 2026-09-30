package com.pocketshrink.app.core.zip

import org.junit.Assert.assertEquals
import org.junit.Test

class ZipArchiveNamingUtilsTest {

    @Test
    fun `generateNumberedArchiveName returns same name if not in existing`() {
        val result = ZipArchiveNamingUtils.generateNumberedArchiveName(
            baseName = "1_archive.zip",
            existingNames = listOf("other_archive.zip")
        )
        assertEquals("1_archive.zip", result)
    }

    @Test
    fun `generateNumberedArchiveName adds (2) when exact name exists`() {
        val result = ZipArchiveNamingUtils.generateNumberedArchiveName(
            baseName = "1_archive.zip",
            existingNames = listOf("1_archive.zip")
        )
        assertEquals("1_archive (2).zip", result)
    }

    @Test
    fun `generateNumberedArchiveName increments index when (2) already exists`() {
        val result = ZipArchiveNamingUtils.generateNumberedArchiveName(
            baseName = "1_archive.zip",
            existingNames = listOf("1_archive.zip", "1_archive (2).zip")
        )
        assertEquals("1_archive (3).zip", result)
    }

    @Test
    fun `generateNumberedArchiveName handles baseName already having (2)`() {
        val result = ZipArchiveNamingUtils.generateNumberedArchiveName(
            baseName = "1_archive (2).zip",
            existingNames = listOf("1_archive.zip", "1_archive (2).zip")
        )
        assertEquals("1_archive (3).zip", result)
    }

    @Test
    fun `generateNumberedArchiveName handles name without zip extension`() {
        val result = ZipArchiveNamingUtils.generateNumberedArchiveName(
            baseName = "camera_archive",
            existingNames = listOf("camera_archive.zip")
        )
        assertEquals("camera_archive (2).zip", result)
    }
}
