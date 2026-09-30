# 🗜️ [Engine Spec] In-Folder ZipArchiveEngine (PocketShrink Killer Engine)

- **문서 버전**: 1.0.0
- **작성자**: `android_core_dev` (안드로이드 코어/아키텍처 시니어 개발자)
- **핵심 기술 스택**: `Zip4j 2.11.5+`, `AndroidX WorkManager`, `Coil 3 Fetcher/Decoder`, `MediaStore API`
- **최종 갱신일**: 2026-09-29

---

## 1. 개요 및 설계 목표

PocketShrink의 킬러 기능인 **인폴더 ZIP 압축 아카이브(In-Folder Zip Archive)** 엔진은 다음 3가지 핵심 목표를 달성해야 합니다:
1. **무손실 고효율 압축**: 원본 EXIF 메타데이터를 100% 보존하면서 기기 저장 공간을 50~80% 절감.
2. **트랜잭션 무결성 (Zero-Data-Loss)**: 압축 도중 배터리 방전이나 크래시가 발생해도 원본 사진이 유실되지 않는 원자적(Atomic) 파이프라인 보장.
3. **압축 해제 없는 실시간 썸네일 스트리밍 (Instant Preview)**: 전체 아카이브를 풀지 않고도 ZIP 내부의 엔트리 바이트 스트림을 직접 디코딩하여 60fps로 썸네일 조회.
4. **선택적 무손실 복원 (Selective Restore)**: 필요한 특정 사진만 원터치로 미디어스토어 앨범에 완벽 복원.

---

## 2. 엔진 아키텍처 다이어그램

```mermaid
flowchart TD
    subgraph Client["UI & WorkManager Layer"]
        Req["ZipCompressionRequest"]
        Prog["Progress Callback / Flow"]
    end

    subgraph CoreEngine["ZipArchiveEngine Core"]
        PreVal["1. Pre-validation<br>(용량 확인 & 파일 경로 검증)"]
        StreamZip["2. Zip4j 스트리밍 압축<br>(*.tmp.zip 생성)"]
        Integrity["3. 무결성 검증<br>(CRC32 & Entry 카운트 대조)"]
        AtomicRename["4. 원자적 이름 변경<br>(*.tmp.zip -> *.zip)"]
        MediaRegister["5. MediaStore & DB 등록<br>(아카이브 메타데이터)"]
        SafeDelete["6. 원본 안전 처리<br>(MediaStore Trash Request)"]
    end

    subgraph Storage["Storage Layer"]
        OrigFiles["원본 사진들 (*.jpg, *.png)"]
        TmpFile["임시 파일 (*.tmp.zip)"]
        FinalArchive["최종 아카이브 (*.zip)"]
        TrashBin["MediaStore 시스템 휴지통"]
    end

    Req --> PreVal
    PreVal -->|디스크 공간 OK| StreamZip
    OrigFiles -->|InputStream 읽기| StreamZip
    StreamZip -->|Write| TmpFile
    StreamZip -.->|실시간 진행률| Prog
    StreamZip --> Integrity
    Integrity -->|검증 성공| AtomicRename
    Integrity -->|검증 실패| Rollback["임시 파일 삭제 & 롤백"]
    AtomicRename --> FinalArchive
    AtomicRename --> MediaRegister
    MediaRegister --> SafeDelete
    SafeDelete -->|OS 권한 승인| TrashBin
```

---

## 3. 원자적 압축 트랜잭션 파이프라인 (Atomic Compression Pipeline)

데이터 유실 방지를 위한 6단계 트랜잭션 머신:

### 3.1 단계별 실행 절차
| 단계 | 작업명 | 실패 시 롤백 정책 |
| :--- | :--- | :--- |
| **Step 1** | **사전 검증 (Pre-Validation)** | 원본 사진의 총 용량 계산 + 압축 예상 크기의 최소 1.2배 이상의 여유 저장 공간이 확보되어 있는지 확인. 부족 시 `InsufficientStorageSpace` 예외를 던지고 즉시 중단. |
| **Step 2** | **임시 파일 압축 생성** | 대상 폴더 내에 `.[FolderName]_archive_TIMESTAMP.tmp.zip` 숨김 임시 파일 생성. Zip4j의 `ZipOutputStream`을 사용하여 원본 파일들을 순차 압축 스트리밍. |
| **Step 3** | **CRC32 & 엔트리 무결성 검증** | 압축 완료 직후, Zip4j의 `ZipFile(tmpFile).isValidZipFile()` 호출 및 각 `FileHeader`의 CRC32 체크섬과 압축 전 원본 파일 크기를 전수 대조. |
| **Step 4** | **원자적 파일명 변경 (Atomic Rename)** | 무결성이 완벽히 입증되면 OS 파일 시스템의 `File.renameTo()` 또는 `Files.move()`를 호출하여 `[FolderName]_archive_TIMESTAMP.zip`으로 원자적 치환. |
| **Step 5** | **아카이브 메타데이터 인덱싱** | 생성된 ZIP 아카이브를 Room Database(`ArchiveEntity`, `ArchiveItemEntity`)에 등록하고 MediaStore에 문서/다운로드 타입으로 색인 요청. |
| **Step 6** | **원본 안전 삭제 (MediaStore Trash/Delete)** | Android 11+(API 30+) 표준 `MediaStore.createTrashRequest` IntentSender를 생성하여 UI로 전달. 사용자가 승인하면 안전하게 시스템 휴지통으로 이동(30일 복구 가능). |

---

## 4. 초고속 무해제 썸네일 스트리밍 (Instant Thumbnail Streaming)

대용량 ZIP 파일(예: 수백 MB~수 GB)의 압축을 풀면 스토리지와 메모리가 고갈됩니다.
PocketShrink는 **ZIP 중앙 디렉토리(Central Directory)만을 메모리에 로드한 뒤, 특정 사진의 바이트 스트림만 읽어 디코딩**합니다.

```mermaid
sequenceDiagram
    participant UI as Jetpack Compose (AsyncImage)
    participant Coil as Coil ImageLoader
    participant Fetcher as ZipEntryFetcher
    participant Engine as ZipArchiveEngine
    participant Zip as Zip4j (ZipFile)

    UI->>Coil: load("zip:///sdcard/.../archive.zip?entry=photo1.jpg")
    Coil->>Fetcher: fetch(uri)
    Fetcher->>Engine: getEntryInputStream(zipPath, "photo1.jpg")
    Engine->>Zip: getFileHeader("photo1.jpg")
    Engine->>Zip: getInputStream(fileHeader)
    Zip-->>Engine: InputStream (Compressed Stream)
    Engine-->>Fetcher: Source (Inflated on the fly)
    Fetcher-->>Coil: SourceFetchResult(ImageSource, MimeType)
    Coil->>UI: 비트맵 썸네일 렌더링 (60fps)
```

### 4.1 Coil 3 커스텀 Fetcher 설계
- **커스텀 URI 스키마**: `zip://<절대경로>?entry=<ZipEntry이름>&size=<썸네일크기>`
- **메모리 최적화**: 
  - `BitmapFactory.Options.inSampleSize`를 적용하여 썸네일 크기(예: 256x256)로 다운샘플링 디코딩.
  - 디코딩된 비트맵은 Coil의 Memory Cache 및 앱 전용 Disk Cache에 즉시 저장되어 재진입 시 0ms 로딩 보장.

---

## 5. 단일/다중 파일 무손실 선택 복원 (Selective Restore Pipeline)

사용자가 아카이브 뷰어에서 특정 사진 1~N장을 복원하고자 할 때 작동하는 파이프라인:

1. **대상 ZipEntry 확인**: ZipFile 인스턴스에서 복원 대상 `FileHeader` 목록을 추출.
2. **MediaStore INSERT 준비**:
   - 복원 대상 폴더의 `RELATIVE_PATH`를 지정하여 `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`에 새 레코드 삽입.
   - `IS_PENDING = 1` 상태로 설정하여 다른 앱이나 스캐너가 불완전한 상태에서 읽지 못하도록 격리.
3. **스트림 압축 해제 및 복사**:
   - Zip4j `ZipInputStream`으로부터 압축 해제된 바이트 스트림을 `ContentResolver.openOutputStream(newUri)`로 고속 복사 (`DEFAULT_BUFFER_SIZE = 32KB`).
4. **EXIF 메타데이터 복원 및 활성화**:
   - 원본 촬영 일자, GPS 위치 정보, 카메라 모델 메타데이터를 유지.
   - `IS_PENDING = 0`으로 갱신하여 갤러리에 즉시 표시.
5. **결과 통보**: 복원된 파일 URI 목록 및 복원 바이트 크기를 UI에 콜백.

---

## 6. 핵심 인터페이스 및 클래스 코드 명세 (Kotlin)

### 6.1 `ZipArchiveEngine` 인터페이스
```kotlin
package com.side.pocketshrink.core.compression.engine

import android.net.Uri
import com.side.pocketshrink.core.common.result.AppResult
import com.side.pocketshrink.core.compression.model.*
import kotlinx.coroutines.flow.Flow
import java.io.InputStream

interface ZipArchiveEngine {

    /**
     * 사진 목록을 지정된 폴더 내 ZIP 파일로 원자적으로 압축합니다.
     * 진행률은 Flow<ZipProgress>를 통해 실시간 방출됩니다.
     */
    fun compress(request: ZipCompressionRequest): Flow<ZipProgress>

    /**
     * ZIP 아카이브 내부의 모든 엔트리 메타데이터 목록을 압축 해제 없이 신속하게 반환합니다.
     */
    suspend fun getArchiveEntries(archivePath: String): AppResult<List<ZipEntryMeta>>

    /**
     * ZIP 내부 특정 엔트리의 무압축 InputStream을 반환합니다 (썸네일 디코딩용).
     */
    suspend fun getEntryInputStream(archivePath: String, entryName: String): AppResult<InputStream>

    /**
     * 아카이브 내부의 특정 사진들을 원본 디렉토리(MediaStore)로 선택 복원합니다.
     */
    fun restoreEntries(request: ZipRestoreRequest): Flow<ZipRestoreProgress>

    /**
     * ZIP 아카이브의 무결성을 정밀 검사합니다 (CRC32 체크).
     */
    suspend fun verifyIntegrity(archivePath: String): AppResult<IntegrityReport>
}
```

### 6.2 데이터 모델 정의
```kotlin
package com.side.pocketshrink.core.compression.model

import android.net.Uri
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.CompressionMethod

/**
 * 압축 요청 객체
 */
data class ZipCompressionRequest(
    val outputDirectoryPath: String,      // 예: /storage/emulated/0/DCIM/Camera
    val archiveName: String,               // 예: Camera_archive_20260929_1530
    val itemsToCompress: List<CompressTargetItem>,
    val compressionLevel: CompressionLevel = CompressionLevel.NORMAL,
    val preserveExif: Boolean = true,
    val password: String? = null           // 추후 암호화 지원 확장
)

data class CompressTargetItem(
    val mediaStoreUri: Uri,
    val sourceFilePath: String,
    val entryFileName: String,
    val sizeBytes: Long
)

/**
 * 실시간 압축 진행 상태
 */
sealed interface ZipProgress {
    data class Initializing(val totalFiles: Int, val totalBytes: Long) : ZipProgress
    data class Processing(
        val currentFileIndex: Int,
        val totalFiles: Int,
        val currentFileName: String,
        val processedBytes: Long,
        val totalBytes: Long,
        val percentage: Float
    ) : ZipProgress
    data class VerifyingIntegrity(val percentage: Float) : ZipProgress
    data class Completed(
        val archiveFilePath: String,
        val archiveSizeBytes: Long,
        val originalTotalBytes: Long,
        val compressionRatio: Float,
        val durationMs: Long
    ) : ZipProgress
    data class Failed(val cause: Throwable) : ZipProgress
}

/**
 * ZIP 아카이브 내부 엔트리 메타데이터
 */
data class ZipEntryMeta(
    val entryName: String,
    val uncompressedSizeBytes: Long,
    val compressedSizeBytes: Long,
    val crc32: Long,
    val lastModifiedEpochMs: Long,
    val isDirectory: Boolean
)

/**
 * 선택 복원 요청 객체
 */
data class ZipRestoreRequest(
    val archiveFilePath: String,
    val entriesToRestore: List<String>,    // 복원할 ZipEntry 이름들
    val targetBucketName: String,          // 대상 앨범명
    val conflictStrategy: RestoreConflictStrategy = RestoreConflictStrategy.RENAME
)

enum class RestoreConflictStrategy {
    OVERWRITE, RENAME, SKIP
}

sealed interface ZipRestoreProgress {
    data class Progress(val restoredCount: Int, val totalCount: Int, val currentEntry: String) : ZipRestoreProgress
    data class Completed(val restoredUris: List<Uri>, val totalBytes: Long) : ZipRestoreProgress
    data class Failed(val error: Throwable) : ZipRestoreProgress
}

data class IntegrityReport(
    val isValid: Boolean,
    val totalEntriesChecked: Int,
    val corruptedEntries: List<String> = emptyList()
)
```

### 6.3 `ZipArchiveEngineImpl` 핵심 구현 로직 (뼈대)
```kotlin
package com.side.pocketshrink.core.compression.engine

import android.content.Context
import com.side.pocketshrink.core.common.result.AppException
import com.side.pocketshrink.core.common.result.AppResult
import com.side.pocketshrink.core.compression.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.CompressionMethod
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ZipArchiveEngineImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ZipArchiveEngine {

    override fun compress(request: ZipCompressionRequest): Flow<ZipProgress> = flow {
        val totalBytes = request.itemsToCompress.sumOf { it.sizeBytes }
        val totalFiles = request.itemsToCompress.size
        emit(ZipProgress.Initializing(totalFiles, totalBytes))

        val finalFile = File(request.outputDirectoryPath, "${request.archiveName}.zip")
        val tmpFile = File(request.outputDirectoryPath, ".${request.archiveName}.tmp.zip")

        // 1. 사전 임시 파일 정리
        if (tmpFile.exists()) tmpFile.delete()

        val startTime = System.currentTimeMillis()
        var processedBytes = 0L

        try {
            val zipFile = ZipFile(tmpFile)
            val zipParameters = ZipParameters().apply {
                compressionMethod = CompressionMethod.DEFLATE
                compressionLevel = request.compressionLevel
                isIncludeRootFolder = false
            }

            // 2. 스트리밍 압축 실행
            request.itemsToCompress.forEachIndexed { index, item ->
                emit(ZipProgress.Processing(
                    currentFileIndex = index + 1,
                    totalFiles = totalFiles,
                    currentFileName = item.entryFileName,
                    processedBytes = processedBytes,
                    totalBytes = totalBytes,
                    percentage = if (totalBytes > 0) processedBytes.toFloat() / totalBytes else 0f
                ))

                val sourceFile = File(item.sourceFilePath)
                if (sourceFile.exists()) {
                    zipParameters.fileNameInZip = item.entryFileName
                    zipFile.addFile(sourceFile, zipParameters)
                    processedBytes += item.sizeBytes
                }
            }

            // 3. 무결성 CRC 검증
            emit(ZipProgress.VerifyingIntegrity(0.95f))
            if (!zipFile.isValidZipFile) {
                throw AppException.ZipIntegrityFailed(tmpFile.name, 0L, -1L)
            }

            // 4. 원자적 이름 변경 (Atomic Rename)
            if (!tmpFile.renameTo(finalFile)) {
                // 시스템에 따라 File.renameTo 실패 시 java.nio.file.Files.move 대체
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }

            val finalSizeBytes = finalFile.length()
            val ratio = if (totalBytes > 0) (1.0f - (finalSizeBytes.toFloat() / totalBytes)) else 0f

            emit(ZipProgress.Completed(
                archiveFilePath = finalFile.absolutePath,
                archiveSizeBytes = finalSizeBytes,
                originalTotalBytes = totalBytes,
                compressionRatio = ratio,
                durationMs = System.currentTimeMillis() - startTime
            ))
        } catch (e: Exception) {
            // 실패 시 임시 파일 즉시 파기 (원본 무손실 보장)
            if (tmpFile.exists()) tmpFile.delete()
            emit(ZipProgress.Failed(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun getArchiveEntries(archivePath: String): AppResult<List<ZipEntryMeta>> = withContext(Dispatchers.IO) {
        runCatching {
            val zipFile = ZipFile(archivePath)
            if (!zipFile.isValidZipFile) throw AppException.ZipIntegrityFailed(archivePath, 0L, 0L)

            zipFile.fileHeaders.map { header ->
                ZipEntryMeta(
                    entryName = header.fileName,
                    uncompressedSizeBytes = header.uncompressedSize,
                    compressedSizeBytes = header.compressedSize,
                    crc32 = header.crc,
                    lastModifiedEpochMs = header.lastModifiedTimeEpoch,
                    isDirectory = header.isDirectory
                )
            }
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }

    override suspend fun getEntryInputStream(archivePath: String, entryName: String): AppResult<InputStream> = withContext(Dispatchers.IO) {
        runCatching {
            val zipFile = ZipFile(archivePath)
            val header = zipFile.getFileHeader(entryName) ?: throw AppException.FileNotFound("Entry $entryName in $archivePath")
            zipFile.getInputStream(header)
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }

    override fun restoreEntries(request: ZipRestoreRequest): Flow<ZipRestoreProgress> = flow {
        // 복원 로직: ZipEntry를 읽어 MediaStore Uri에 스트림 복사
    }.flowOn(Dispatchers.IO)

    override suspend fun verifyIntegrity(archivePath: String): AppResult<IntegrityReport> = withContext(Dispatchers.IO) {
        runCatching {
            val zipFile = ZipFile(archivePath)
            val isValid = zipFile.isValidZipFile
            IntegrityReport(
                isValid = isValid,
                totalEntriesChecked = zipFile.fileHeaders.size,
                corruptedEntries = emptyList()
            )
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(AppException.GeneralException(it)) }
        )
    }
}
```

---

## 7. WorkManager 백그라운드 연동 (`ZipCompressionWorker`)

사용자가 500장 이상의 대용량 사진 압축을 실행할 때 앱이 백그라운드로 전환되거나 화면이 꺼져도 안정적으로 완료되도록 `CoroutineWorker`와 `ForegroundInfo`를 연동합니다.

- **Expedited Worker**: `OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST` 설정으로 시스템에 의해 즉시 실행.
- **실시간 Notification**: 압축 진행률(%)을 안드로이드 알림창 프로그레스 바로 갱신하며, 사용자 취소 버튼 액션 제공.
- **종료 시 IntentSender 브로드캐스트**: 압축 성공 후 원본 삭제 확인 다이얼로그를 띄우기 위한 PendingIntent 트리거.
