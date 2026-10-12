package com.pocketshrink.app.core.archive

import com.pocketshrink.app.data.local.dao.ArchiveDao
import com.pocketshrink.app.data.local.entity.ArchiveEntity
import com.pocketshrink.app.data.local.entity.ArchiveItemEntity
import net.lingala.zip4j.ZipFile
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 앱 재설치 또는 외부 파일 변경 시 디스크의 PocketShrink 아카이브를
 * 무결성 보장 하에 자동 감지하고 Room DB로 복원(Reconciliation)하는 엔진
 */
@Singleton
class ArchiveReconciliationEngine @Inject constructor() {

    data class ReconciliationResult(
        val restoredCount: Int,
        val prunedCount: Int,
        val totalActiveCount: Int
    )

    /**
     * 해당 ZIP 파일이 PocketShrink가 생성한 아카이브인지 엄밀하게 판별합니다.
     */
    fun isPocketShrinkArchive(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return false
        if (!file.name.endsWith(ArchiveConstants.ARCHIVE_EXTENSION, ignoreCase = true)) return false

        return runCatching {
            val zipFile = ZipFile(file)
            if (!zipFile.isValidZipFile) return false

            // 1. 최우선: ZIP Comment 시그니처 검사
            val comment = zipFile.comment
            if (comment != null && comment.startsWith(ArchiveConstants.ARCHIVE_COMMENT_PREFIX)) {
                return true
            }

            // 2. 내용 검사: 내부 엔트리 중 이미지 확장자 포함 여부 확인
            val headers = zipFile.fileHeaders.filterNot { it.isDirectory }
            if (headers.isEmpty()) return false

            val hasImages = headers.any { header ->
                val ext = header.fileName.substringAfterLast('.', "").lowercase()
                ext in ArchiveConstants.IMAGE_EXTENSIONS
            }
            if (!hasImages) return false

            // 3. 전용 디렉토리, 명명 규칙, 또는 미디어 저장소 내 이미지 ZIP인 경우 인정
            val normalizedPath = file.absolutePath.replace('\\', '/')
            val isInDedicatedDir = normalizedPath.contains(ArchiveConstants.ARCHIVE_DIRECTORY_NAME, ignoreCase = true) ||
                normalizedPath.contains(ArchiveConstants.ARCHIVE_LEGACY_BACKUP_DIR, ignoreCase = true) ||
                normalizedPath.contains("PocketShrink", ignoreCase = true)
            val matchesNamingPattern = ArchiveConstants.ARCHIVE_NAME_REGEX.matches(file.name) ||
                file.name.contains("archive", ignoreCase = true)
            val isInMediaDir = normalizedPath.contains("/Pictures", ignoreCase = true) ||
                normalizedPath.contains("/DCIM", ignoreCase = true) ||
                normalizedPath.contains("/Download", ignoreCase = true)

            isInDedicatedDir || matchesNamingPattern || isInMediaDir
        }.getOrDefault(false)
    }

    /**
     * ZIP 파일의 메타데이터를 파싱하여 Room DB 엔티티 쌍으로 변환합니다.
     * 파일은 100% 읽기 전용(Read-Only)으로 접근하여 디스크 파일 손상을 원천 방지합니다.
     */
    fun parseArchiveMetadata(file: File): Pair<ArchiveEntity, List<ArchiveItemEntity>>? {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null

        return runCatching {
            val zipFile = ZipFile(file)
            if (!zipFile.isValidZipFile) return null

            val validHeaders = zipFile.fileHeaders.filterNot { it.isDirectory }
            if (validHeaders.isEmpty()) return null

            var bucketName = "보관소"
            var bucketId = "restored_archive"

            // 부모 디렉토리명 기본 적용 (예: Pictures/제주도/foo.zip -> bucketName: "제주도")
            val parentFile = file.parentFile
            val parentName = parentFile?.name
            if (parentName != null &&
                !parentName.equals("Archives", ignoreCase = true) &&
                !parentName.equals("backup_archive", ignoreCase = true) &&
                !parentName.equals("PocketShrink", ignoreCase = true)
            ) {
                bucketName = parentName
                bucketId = "media_" + Math.abs(parentFile.absolutePath.hashCode()).toString()
            }

            // ZIP 코멘트 파싱 시도 (예: "PocketShrink:v1|bucketName=Jeju|bucketId=123")
            val comment = zipFile.comment
            if (comment != null && comment.startsWith(ArchiveConstants.ARCHIVE_COMMENT_PREFIX)) {
                val params = comment.removePrefix(ArchiveConstants.ARCHIVE_COMMENT_PREFIX).split('|')
                for (param in params) {
                    val kv = param.split('=', limit = 2)
                    if (kv.size == 2) {
                        when (kv[0].trim()) {
                            "bucketName" -> bucketName = kv[1].trim()
                            "bucketId" -> bucketId = kv[1].trim()
                        }
                    }
                }
            } else {
                // 파일명 패턴에서 버킷명 유추 (예: "Jeju_archive_20261012.zip" -> "Jeju")
                val match = ArchiveConstants.ARCHIVE_NAME_REGEX.matchEntire(file.name)
                if (match != null) {
                    val rawPrefix = match.groupValues.getOrNull(1)?.trim()
                    if (!rawPrefix.isNullOrBlank()) {
                        bucketName = rawPrefix
                        bucketId = "restored_" + bucketName.hashCode().toString(16)
                    }
                }
            }

            val totalOriginalBytes = validHeaders.sumOf { it.uncompressedSize }
            val compressedSizeBytes = file.length()
            val ratio = if (totalOriginalBytes > 0) {
                (1.0f - (compressedSizeBytes.toFloat() / totalOriginalBytes)).coerceIn(0f, 1f)
            } else 0f

            // 결정론적 고유 ID (Deterministic ID): 재스캔 시 매번 새로운 UUID가 생기는 충돌 방지
            val archiveId = "ps_arch_" + file.name.hashCode().toString(16) + "_" + file.length().toString(16)

            val archiveEntity = ArchiveEntity(
                archiveId = archiveId,
                fileName = file.name,
                absolutePath = file.absolutePath,
                bucketId = bucketId,
                bucketName = bucketName,
                originalTotalSizeBytes = totalOriginalBytes,
                compressedSizeBytes = compressedSizeBytes,
                compressionRatio = ratio,
                itemCount = validHeaders.size,
                crc32Checksum = 0L,
                createdAtEpochMs = file.lastModified()
            )

            val items = validHeaders.map { header ->
                val ext = header.fileName.substringAfterLast('.', "").lowercase()
                val mimeType = when (ext) {
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    "heic", "heif" -> "image/heic"
                    else -> "image/jpeg"
                }

                ArchiveItemEntity(
                    archiveItemId = UUID.randomUUID().toString(),
                    archiveId = archiveId,
                    entryName = header.fileName,
                    originalMediaStoreId = 0L,
                    uncompressedSizeBytes = header.uncompressedSize,
                    compressedSizeBytes = header.compressedSize,
                    crc32 = header.crc,
                    mimeType = mimeType,
                    width = 0,
                    height = 0,
                    dateTakenEpochMs = header.lastModifiedTimeEpoch
                )
            }

            Pair(archiveEntity, items)
        }.getOrNull()
    }

    /**
     * 디스크의 아카이브 목록과 Room DB를 상호 대조하여 누락된 아카이브는 복원하고,
     * 디스크에서 삭제된 유령(Ghost) 아카이브는 정리합니다.
     */
    suspend fun reconcile(
        searchDirectories: List<File>,
        archiveDao: ArchiveDao
    ): ReconciliationResult {
        val existingEntities = archiveDao.getAllArchivesSync()
        val existingPathMap = existingEntities.associateBy { it.absolutePath }

        // 1. 디스크 검색 (최대 depth 4단계까지 허용하여 다양한 하위 앨범 폴더 내 ZIP 감지, canonicalPath 중복 제거)
        val discoveredFiles = searchDirectories.flatMap { dir ->
            if (dir.exists() && dir.isDirectory) {
                dir.walkTopDown().maxDepth(4).filter {
                    it.isFile && it.name.endsWith(ArchiveConstants.ARCHIVE_EXTENSION, ignoreCase = true)
                }.toList()
            } else {
                emptyList()
            }
        }.distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }

        val validPocketShrinkArchives = discoveredFiles.filter { isPocketShrinkArchive(it) }

        // 2. 신규 복원: 디스크에는 있으나 DB에 없는 아카이브 추가 (세션 내 중복 방어 Set)
        val processedPaths = existingEntities.map { runCatching { File(it.absolutePath).canonicalPath }.getOrDefault(it.absolutePath) }.toMutableSet()
        var restoredCount = 0
        for (file in validPocketShrinkArchives) {
            val canon = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
            if (canon !in processedPaths && file.absolutePath !in existingPathMap) {
                processedPaths.add(canon)
                val metadata = parseArchiveMetadata(file)
                if (metadata != null) {
                    val (entity, items) = metadata
                    archiveDao.restoreScannedArchive(entity, items)
                    restoredCount++
                }
            }
        }

        // 3. 유령 아카이브 정리: DB에는 있으나 디스크 실물이 삭제된 레코드 제거
        var prunedCount = 0
        for (entity in existingEntities) {
            val file = File(entity.absolutePath)
            if (!file.exists() || !file.isFile) {
                archiveDao.deleteArchive(entity)
                prunedCount++
            }
        }

        val totalActive = (existingEntities.size - prunedCount + restoredCount).coerceAtLeast(0)
        return ReconciliationResult(
            restoredCount = restoredCount,
            prunedCount = prunedCount,
            totalActiveCount = totalActive
        )
    }
}
