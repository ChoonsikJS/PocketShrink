package com.pocketshrink.app.core.zip

import android.content.ContextWrapper
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ZipArchiveRestoreTest {

    private lateinit var tempDir: File
    private lateinit var engine: ZipArchiveEngineImpl

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("ps_restore_test").toFile()
        engine = ZipArchiveEngineImpl(ContextWrapper(null))
        engine.picturesDirProvider = { tempDir }
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    private fun addEntry(zip: File, name: String, content: String, password: String? = null) {
        val params = ZipParameters().apply {
            fileNameInZip = name
            if (password != null) {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.ZIP_STANDARD
            }
        }
        val zipFile = if (password != null) ZipFile(zip, password.toCharArray()) else ZipFile(zip)
        zipFile.addStream(content.byteInputStream(), params)
    }

    @Test
    fun `restore emits Completed and removes restored entries from archive`() = runBlocking {
        val zip = File(tempDir, "a.zip")
        addEntry(zip, "IMG_1.jpg", "ZIPPED_1")
        addEntry(zip, "IMG_2.jpg", "ZIPPED_2")

        val last = engine.restoreEntries(zip.absolutePath, emptyList(), "album").toList().last()

        assertTrue("expected Completed but was $last", last is ZipRestoreProgress.Completed)
        assertEquals(2, (last as ZipRestoreProgress.Completed).restoredUris.size)
        assertEquals("ZIPPED_1", File(tempDir, "album/IMG_1.jpg").readText())
        assertEquals("ZIPPED_2", File(tempDir, "album/IMG_2.jpg").readText())
        assertFalse("empty archive should be deleted", zip.exists())
    }

    @Test
    fun `failed restore rolls back only files it wrote and keeps pre-existing photo`() = runBlocking {
        val album = File(tempDir, "album").apply { mkdirs() }
        val existing = File(album, "IMG_1.jpg").apply { writeText("ORIGINAL") }

        val zip = File(tempDir, "a.zip")
        addEntry(zip, "IMG_1.jpg", "ZIPPED_1")
        // 비밀번호 없이 열면 읽기에서 실패하는 엔트리로 복원 도중 실패를 재현
        addEntry(zip, "IMG_2.jpg", "ZIPPED_2", password = "secret")

        val last = engine.restoreEntries(zip.absolutePath, emptyList(), "album").toList().last()

        assertTrue("expected Failed but was $last", last is ZipRestoreProgress.Failed)
        assertEquals("ORIGINAL", existing.readText())
        assertEquals(listOf("IMG_1.jpg"), album.list()!!.sorted())
        assertEquals(2, ZipFile(zip).fileHeaders.size)
    }
}
