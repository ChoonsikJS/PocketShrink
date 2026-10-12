package com.pocketshrink.app.core.archive

import com.pocketshrink.app.data.local.dao.ArchiveDao
import com.pocketshrink.app.data.local.entity.ArchiveEntity
import com.pocketshrink.app.data.local.entity.ArchiveItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files

class ArchiveReconciliationEngineTest {

    private lateinit var tempDir: File
    private lateinit var engine: ArchiveReconciliationEngine

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("ps_archive_test").toFile()
        engine = ArchiveReconciliationEngine()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    private fun createZipFile(
        fileName: String,
        entries: Map<String, ByteArray>,
        comment: String? = null
    ): File {
        val zipFileOnDisk = File(tempDir, fileName)
        val zipFile = ZipFile(zipFileOnDisk)

        entries.forEach { (entryName, data) ->
            val params = ZipParameters().apply {
                this.fileNameInZip = entryName
            }
            zipFile.addStream(ByteArrayInputStream(data), params)
        }

        comment?.let { zipFile.setComment(it) }
        return zipFileOnDisk
    }

    @Test
    fun `isPocketShrinkArchive recognizes zip with PocketShrink comment`() {
        val zip = createZipFile(
            fileName = "custom_trip.zip",
            entries = mapOf("photo1.jpg" to ByteArray(100)),
            comment = "PocketShrink:v1|bucketName=Trip|bucketId=123"
        )

        assertTrue(engine.isPocketShrinkArchive(zip))
    }

    @Test
    fun `isPocketShrinkArchive recognizes legacy archive pattern with images`() {
        val zip = createZipFile(
            fileName = "Camera_archive_20261012.zip",
            entries = mapOf("IMG_001.jpg" to ByteArray(100), "IMG_002.png" to ByteArray(200)),
            comment = null
        )

        assertTrue(engine.isPocketShrinkArchive(zip))
    }

    @Test
    fun `isPocketShrinkArchive rejects normal zip containing non-image files`() {
        val zip = createZipFile(
            fileName = "documents.zip",
            entries = mapOf("notes.txt" to ByteArray(100), "data.csv" to ByteArray(200)),
            comment = null
        )

        assertFalse(engine.isPocketShrinkArchive(zip))
    }

    @Test
    fun `parseArchiveMetadata extracts correct size, count, and items`() {
        val dummyData1 = ByteArray(500)
        val dummyData2 = ByteArray(1000)
        val zip = createZipFile(
            fileName = "Jeju_archive_20261012.zip",
            entries = mapOf("IMG_01.jpg" to dummyData1, "IMG_02.jpg" to dummyData2),
            comment = "PocketShrink:v1|bucketName=Jeju|bucketId=999"
        )

        val metadata = engine.parseArchiveMetadata(zip)
        assertNotNull(metadata)

        val (entity, items) = metadata!!
        assertEquals("Jeju_archive_20261012.zip", entity.fileName)
        assertEquals("Jeju", entity.bucketName)
        assertEquals("999", entity.bucketId)
        assertEquals(2, entity.itemCount)
        assertEquals(1500L, entity.originalTotalSizeBytes)
        assertEquals(2, items.size)
        assertTrue(items.any { it.entryName == "IMG_01.jpg" && it.uncompressedSizeBytes == 500L })
        assertTrue(items.any { it.entryName == "IMG_02.jpg" && it.uncompressedSizeBytes == 1000L })
    }

    @Test
    fun `reconcile restores missing archives into Room DB and prunes ghosts`() = runBlocking {
        // 1. 디스크에 2개의 PocketShrink 아카이브 생성
        val archive1 = createZipFile(
            fileName = "vacation_archive_20260101.zip",
            entries = mapOf("beach.jpg" to ByteArray(800)),
            comment = "PocketShrink:v1|bucketName=Vacation|bucketId=101"
        )
        val archive2 = createZipFile(
            fileName = "party_archive_20260202.zip",
            entries = mapOf("cake.jpg" to ByteArray(600)),
            comment = "PocketShrink:v1|bucketName=Party|bucketId=102"
        )
        // 2. 일반 zip도 1개 생성 (복원되면 안 됨)
        createZipFile(
            fileName = "ignore_me.zip",
            entries = mapOf("code.java" to ByteArray(200))
        )

        // 3. Fake ArchiveDao 준비
        val fakeDao = FakeArchiveDao()

        // DB에는 archive1은 이미 있고, 실물이 삭제된 ghost_archive.zip이 등록되어 있는 상태 모사
        val ghostEntity = ArchiveEntity(
            archiveId = "ghost_id",
            fileName = "ghost_archive.zip",
            absolutePath = File(tempDir, "ghost_archive.zip").absolutePath,
            bucketId = "999",
            bucketName = "Ghost",
            originalTotalSizeBytes = 1000L,
            compressedSizeBytes = 500L,
            compressionRatio = 0.5f,
            itemCount = 1,
            crc32Checksum = 0L,
            createdAtEpochMs = 1000L
        )
        val existingArchive1Entity = ArchiveEntity(
            archiveId = "arch1_id",
            fileName = archive1.name,
            absolutePath = archive1.absolutePath,
            bucketId = "101",
            bucketName = "Vacation",
            originalTotalSizeBytes = 800L,
            compressedSizeBytes = archive1.length(),
            compressionRatio = 0.5f,
            itemCount = 1,
            crc32Checksum = 0L,
            createdAtEpochMs = 1000L
        )

        fakeDao.archives[existingArchive1Entity.archiveId] = existingArchive1Entity
        fakeDao.archives[ghostEntity.archiveId] = ghostEntity

        // 4. 동기화 실행
        val result = engine.reconcile(
            searchDirectories = listOf(tempDir),
            archiveDao = fakeDao
        )

        // 5. 검증: archive2만 신규 복원되고, ghostEntity는 prune되어야 함
        assertEquals(1, result.restoredCount)
        assertEquals(1, result.prunedCount)
        assertEquals(2, fakeDao.archives.size) // existingArchive1 + restored archive2

        val restoredArchive = fakeDao.archives.values.first { it.fileName == "party_archive_20260202.zip" }
        assertEquals("Party", restoredArchive.bucketName)
        assertEquals(1, fakeDao.archiveItems[restoredArchive.archiveId]?.size)
        assertEquals("cake.jpg", fakeDao.archiveItems[restoredArchive.archiveId]?.first()?.entryName)

        assertFalse(fakeDao.archives.containsKey("ghost_id"))

        // 6. 멱등성(Idempotency) 검증: 연속 2회 실행 시 중복 추가/삭제가 0이어야 함
        val secondResult = engine.reconcile(
            searchDirectories = listOf(tempDir),
            archiveDao = fakeDao
        )
        assertEquals(0, secondResult.restoredCount)
        assertEquals(0, secondResult.prunedCount)
        assertEquals(2, secondResult.totalActiveCount)
    }

    @Test
    fun `isPocketShrinkArchive handles zero-byte or corrupted files safely`() {
        val emptyFile = File(tempDir, "corrupted_archive_2026.zip").apply {
            createNewFile()
        }
        assertFalse(engine.isPocketShrinkArchive(emptyFile))
        assertNull(engine.parseArchiveMetadata(emptyFile))
    }

    @Test
    fun `reconcile discovers archives in nested subdirectories`() = runBlocking {
        val subDir = File(tempDir, "sub_folder").apply { mkdirs() }
        val nestedZip = File(subDir, "nested_archive_2026.zip")
        val zip = ZipFile(nestedZip)
        val params = ZipParameters().apply { fileNameInZip = "photo.jpg" }
        zip.addStream(ByteArrayInputStream(ByteArray(300)), params)
        zip.setComment("PocketShrink:v1|bucketName=Nested|bucketId=sub1")

        val fakeDao = FakeArchiveDao()
        val result = engine.reconcile(
            searchDirectories = listOf(tempDir),
            archiveDao = fakeDao
        )

        assertEquals(1, result.restoredCount)
        assertEquals("Nested", fakeDao.archives.values.first().bucketName)
    }

    private class FakeArchiveDao : ArchiveDao {
        val archives = mutableMapOf<String, ArchiveEntity>()
        val archiveItems = mutableMapOf<String, MutableList<ArchiveItemEntity>>()

        override fun getAllArchivesFlow(): Flow<List<ArchiveEntity>> = flowOf(archives.values.toList())

        override suspend fun getAllArchivesSync(): List<ArchiveEntity> = archives.values.toList()

        override fun getArchivesByFolderFlow(bucketId: String, folderName: String?): Flow<List<ArchiveEntity>> =
            flowOf(archives.values.filter { it.bucketId == bucketId }.toList())

        override suspend fun getArchivesByBucket(bucketId: String, folderName: String?): List<ArchiveEntity> =
            archives.values.filter { it.bucketId == bucketId }.toList()

        override suspend fun findArchiveByFile(fileName: String, path: String): ArchiveEntity? =
            archives.values.firstOrNull { it.fileName == fileName || it.absolutePath == path }

        override suspend fun getArchiveById(archiveId: String): ArchiveEntity? = archives[archiveId]

        override fun getTotalSavedBytesFlow(): Flow<Long?> =
            flowOf(archives.values.sumOf { it.originalTotalSizeBytes - it.compressedSizeBytes })

        override suspend fun insertArchive(archive: ArchiveEntity) {
            archives[archive.archiveId] = archive
        }

        override suspend fun deleteArchive(archive: ArchiveEntity) {
            archives.remove(archive.archiveId)
            archiveItems.remove(archive.archiveId)
        }

        override suspend fun updateArchive(archive: ArchiveEntity) {
            archives[archive.archiveId] = archive
        }

        override fun getItemsForArchiveFlow(archiveId: String): Flow<List<ArchiveItemEntity>> =
            flowOf(archiveItems[archiveId]?.toList() ?: emptyList())

        override suspend fun insertArchiveItems(items: List<ArchiveItemEntity>) {
            items.forEach { item ->
                archiveItems.getOrPut(item.archiveId) { mutableListOf() }.add(item)
            }
        }

        override suspend fun deleteItemsByArchiveId(archiveId: String) {
            archiveItems.remove(archiveId)
        }

        override suspend fun deleteItemsByEntryNames(archiveId: String, entryNames: List<String>) {
            archiveItems[archiveId]?.removeAll { it.entryName in entryNames }
        }

        override suspend fun getItemCountForArchive(archiveId: String): Int =
            archiveItems[archiveId]?.size ?: 0
    }
}
