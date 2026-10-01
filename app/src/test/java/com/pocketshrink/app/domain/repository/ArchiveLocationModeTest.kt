package com.pocketshrink.app.domain.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ArchiveLocationModeTest {

    @Test
    fun `ArchiveLocationMode contains expected titles and descriptions`() {
        val inFolder = ArchiveLocationMode.IN_FOLDER
        assertEquals("기존 사진 폴더에 저장", inFolder.title)
        assertNotNull(inFolder.description)

        val dedicated = ArchiveLocationMode.DEDICATED_FOLDER
        assertEquals("전용 보관함 폴더에 저장", dedicated.title)
        assertNotNull(dedicated.description)
    }

    @Test
    fun `ArchiveLocationMode values can be retrieved by name`() {
        assertEquals(ArchiveLocationMode.IN_FOLDER, ArchiveLocationMode.valueOf("IN_FOLDER"))
        assertEquals(ArchiveLocationMode.DEDICATED_FOLDER, ArchiveLocationMode.valueOf("DEDICATED_FOLDER"))
    }
}
