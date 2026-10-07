# 🚀 Sprint 3.6 Implementation Plan: Realtime Folder Count, Compression UX & Empty Folder Cleanup

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 
1. 앨범/폴더 목록 사진 수를 Room DB의 유효 사진과 실시간 조인 집계하여 폴더 진입 전에도 0ms 즉각 동기화.
2. 압축 진행 시 전체화면 블로킹 스피너를 제거하고, 실시간 진행률 팝업 다이얼로그 + 하단 미니 플로팅 캡슐 바(백그라운드 전환)로 멀티태스킹 UX 제공.
3. 폴더 내 모든 사진 압축 및 원본 삭제 시, 빈 원본 폴더 정리 및 ZIP을 팟샤 전용 보관함(`PocketShrink/Archives`)으로 이동하는 확인 다이얼로그 및 파이프라인 구현.

**Architecture:** 
- Core/DB: `FolderDao`에 `FolderWithRealtimeCount` 집계 쿼리를 추가하여 `PhotoRepositoryImpl.getAllFolders()`의 반응형 동기화 보장.
- Core/Archive: 싱글톤 `@Singleton` `ArchiveProgressManager`를 도입하여 전역 `StateFlow<ArchiveProgressState>` 제공 및 `ArchiveRepositoryImpl` 루프와 연동.
- Feature/UI: `ArchiveProgressDialog`(모달 진행률) 및 `ArchiveFloatingMiniBar`(미니멀 플로팅 게이지 바) 컴포저블 구현 및 `FolderOrganizerScreen`, `FolderDetailScreen` 바인딩.
- Feature/Folder: 전수 압축 완료 시 `FolderCleanupConfirmDialog` 표출 및 팟샤 전용 폴더 이동 + 물리 디렉토리 정리 UseCase 실행.

**Tech Stack:** Kotlin, Jetpack Compose, Room (Flow & DAO Left Join), StateFlow/Coroutines, Material Design 3, JUnit4.

---

### Task 1: Core/DB Realtime Folder Count & Cover Sync (`SYNC-01`)

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/data/local/dao/FolderDao.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt`
- Test: `app/src/test/java/com/pocketshrink/app/data/repository/FolderRealtimeSyncTest.kt`

- [ ] **Step 1: Write unit test for realtime folder count mapping**
  - Create `FolderRealtimeSyncTest.kt` verifying that changes in photos reflect in folder count without entering folder.

- [ ] **Step 2: Run test to verify it fails**
  - Run: `./gradlew testDebugUnitTest --tests com.pocketshrink.app.data.repository.FolderRealtimeSyncTest`

- [ ] **Step 3: Implement FolderWithRealtimeCount query in FolderDao**
  - Add `FolderWithRealtimeCount` data class:
    ```kotlin
    data class FolderWithRealtimeCount(
        @Embedded val folder: FolderEntity,
        @ColumnInfo(name = "realtime_photo_count") val realtimePhotoCount: Int,
        @ColumnInfo(name = "realtime_total_size") val realtimeTotalSize: Long,
        @ColumnInfo(name = "latest_photo_uri") val latestPhotoUri: String?
    )
    ```
  - Add `@Query` in `FolderDao`:
    ```sql
    SELECT f.*, 
           COUNT(p.media_store_id) AS realtime_photo_count,
           COALESCE(SUM(p.size_bytes), 0) AS realtime_total_size,
           (SELECT uri_string FROM photos WHERE (bucket_id = f.bucket_id OR bucket_name = f.bucket_name) AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC LIMIT 1) AS latest_photo_uri
    FROM folders f
    LEFT JOIN photos p ON (p.bucket_id = f.bucket_id OR p.bucket_name = f.bucket_name) AND p.is_trash_pending = 0 AND p.is_archived = 0
    GROUP BY f.bucket_id
    ORDER BY f.is_pinned DESC, f.bucket_name ASC
    ```

- [ ] **Step 4: Update PhotoRepositoryImpl.getAllFolders() to use realtime count**
  - Map `realtimePhotoCount`, `realtimeTotalSize`, and `latestPhotoUri ?: folder.coverPhotoUri` into `Folder` domain model.

- [ ] **Step 5: Run unit tests to verify pass**
  - Run: `./gradlew testDebugUnitTest --tests com.pocketshrink.app.data.repository.FolderRealtimeSyncTest`

---

### Task 2: Core Singleton `ArchiveProgressManager` & Repository Integration (`COMP-01`)

**Files:**
- Create: `app/src/main/java/com/pocketshrink/app/core/archive/ArchiveProgressManager.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/ArchiveRepositoryImpl.kt`
- Test: `app/src/test/java/com/pocketshrink/app/core/archive/ArchiveProgressManagerTest.kt`

- [ ] **Step 1: Write unit test for ArchiveProgressManager**
  - Test start, updateProgress, setMinimized, finish transitions.

- [ ] **Step 2: Implement ArchiveProgressManager**
  - Define `ArchiveProgressState(isCompressing, progressPercentage, currentFileName, currentCount, totalCount, targetFolderName, isMinimized, savedBytes)`.
  - Provide reactive `StateFlow<ArchiveProgressState>`.

- [ ] **Step 3: Wire ArchiveRepositoryImpl to update ArchiveProgressManager**
  - In `compressFolderPhotos` and `mergePhotosToArchive`, notify `ArchiveProgressManager.startCompression`, `updateProgress`, and `finishCompression`.

- [ ] **Step 4: Run unit tests to verify pass**
  - Run: `./gradlew testDebugUnitTest --tests com.pocketshrink.app.core.archive.ArchiveProgressManagerTest`

---

### Task 3: Core Archive Moving to Dedicated Folder & Empty Folder Cleanup (`CLEAN-01 Core`)

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/domain/repository/ArchiveRepository.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/ArchiveRepositoryImpl.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt`

- [ ] **Step 1: Implement moveArchiveToDedicatedFolder in ArchiveRepositoryImpl**
  - Moves generated ZIP to `/sdcard/PocketShrink/Archives/`.
  - Updates `archives` table record (`absolute_path`, `bucket_id = "backup_archive"`, `bucket_name = "백업 보관소"`).

- [ ] **Step 2: Implement cleanupEmptyFolder in PhotoRepositoryImpl**
  - Checks if physical folder has no remaining photos, deletes directory with `dir.delete()`.
  - Removes folder row from `folders` table via `folderDao.deleteFolderById(bucketId)`.

- [ ] **Step 3: Run unit tests to ensure compilation and repository integrity**
  - Run: `./gradlew testDebugUnitTest`

---

### Task 4: UI Archive Progress Dialog & Minimized Floating Bar (`COMP-02`)

**Files:**
- Create: `app/src/main/java/com/pocketshrink/app/feature/archive/ArchiveProgressDialog.kt`
- Create: `app/src/main/java/com/pocketshrink/app/feature/archive/ArchiveFloatingMiniBar.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderDetailScreen.kt` & `FolderDetailViewModel.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt` & `FolderOrganizerViewModel.kt`

- [ ] **Step 1: Implement ArchiveProgressDialog**
  - Displays "ZIP 압축 진행 중", current photo count / total (percentage), current file name, progress bar.
  - Includes `[백그라운드로 전환]` button which calls `archiveProgressManager.setMinimized(true)`.

- [ ] **Step 2: Implement ArchiveFloatingMiniBar**
  - Renders a floating capsule bar at bottom when `isCompressing && isMinimized`.
  - Displays mini animated progress and count, tapping it restores full `ArchiveProgressDialog`.

- [ ] **Step 3: Remove fullscreen blocking CircularProgressIndicator in FolderDetailScreen**
  - Replace blocking spinner with `ArchiveProgressDialog` and `ArchiveFloatingMiniBar`.
  - Allow user to continue interacting with folder or navigate back freely while compressing.

- [ ] **Step 4: Integrate ArchiveFloatingMiniBar into FolderOrganizerScreen**
  - Display mini floating bar when minimized compression is active.

---

### Task 5: UI Folder Cleanup & Dedicated Move Dialog (`CLEAN-01 UI`)

**Files:**
- Create: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderCleanupConfirmDialog.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerViewModel.kt` & `FolderOrganizerScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderDetailViewModel.kt` & `FolderDetailScreen.kt`

- [ ] **Step 1: Implement FolderCleanupConfirmDialog**
  - Title: "폴더 정리 및 아카이브 이동"
  - Body: "'{folderName}' 폴더의 모든 사진이 압축되었습니다. 빈 원본 폴더를 깔끔하게 삭제하고 생성된 ZIP 파일을 팟샤 전용 보관함('PocketShrink/Archives')으로 이동할까요?"
  - Button 1: "팟샤 폴더로 이동 & 폴더 삭제"
  - Button 2: "현재 위치 유지"

- [ ] **Step 2: Hook whole-folder compression detection in FolderOrganizerViewModel & FolderDetailViewModel**
  - If `deleteOriginal == true` and all photos in the folder were compressed:
    Store pending cleanup info `(archiveId, bucketId, folderName)` and open dialog.
  - On confirm: invoke `moveArchiveToDedicatedFolder` + `cleanupEmptyFolder`.

---

### Task 6: Rigorous Verification, Code Review & APK Generation (`VERIFY`)

**Files:**
- Whole codebase verification

- [ ] **Step 1: Run complete Gradle unit test suite**
  - Run: `./gradlew testDebugUnitTest`

- [ ] **Step 2: Dispatch `code-reviewer` subagent**
  - Review implementation against design spec, check memory, coroutine scopes, and UI responsiveness.

- [ ] **Step 3: Build Debug APK and update Desktop copy**
  - Run: `./gradlew assembleDebug`
  - Copy `app/build/outputs/apk/debug/app-debug.apk` to `C:\Users\SSAFY\Desktop\PocketShrink_테스트.apk`.
