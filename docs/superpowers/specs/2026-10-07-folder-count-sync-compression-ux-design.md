# 📋 Design Spec: Folder Realtime Count Sync, Non-blocking Compression UX & Empty Folder Cleanup

- **날짜**: 2026-10-07
- **작성자**: PocketShrink Multi-Agent Team (`scrum_secretary`, `ui_ux_designer`, `android_core_dev`, `android_ui_dev`)
- **상태**: 승인 대기 (Pending Review)
- **주제**:
  1. 앨범/폴더 목록 사진 수 실시간 동기화 (폴더 진입 전 즉시 반영)
  2. 압축 중 실시간 진행률 팝업 및 백그라운드 전환(하단 미니 플로팅 캡슐) UX 구현
  3. 폴더 내 모든 파일 압축 완료 시 빈 원본 폴더 삭제 & 팟샤 전용 보관함 이동 다이얼로그

---

## 1. 배경 및 문제 정의 (Context & Problem Statement)

### 1.1 앨범/폴더 내 사진 수 지연 갱신 (Stale Photo Count)
- **현상**: 스와이프 정리나 사진 삭제 후 앨범 화면(`FolderOrganizerScreen`)으로 돌아왔을 때, 이전 사진 장수가 그대로 표시됨. 해당 폴더를 탭하고 들어간 후에야 사진 장수가 갱신됨.
- **원인**: `folders` 테이블의 `photo_count` 컬럼이 정적으로 저장되어 있고, `syncFolderPhotos` 호출 시에만 갱신됨.
- **해결 방안**:
  - `FolderDao`에 `photos` 테이블(`is_trash_pending = 0 AND is_archived = 0`)과 조인하여 실제 사진 수와 총 용량, 최신 커버 사진을 동적으로 집계하는 `getAllFoldersWithRealtimeCountsFlow()` 쿼리를 추가하거나,
  - `PhotoRepository.getAllFolders()`에서 `folders`와 `photos`의 실시간 집계 결과를 매핑하여 Flow로 방출.
  - 이렇게 하면 사용자가 사진을 삭제/보관/이동/복원하는 즉시 Room의 Reactive Flow에 의해 앨범 목록 화면이 폴더 진입 전에도 실시간으로 100% 일치된 수치를 보여줌.

### 1.2 압축 중 블로킹 로딩 UX (Blocking Spinner UX)
- **현상**: `FolderDetailScreen` 등에서 사진 압축을 실행하면, 화면 전체가 스피너 하나로 덮이고 아무런 진행 상황(진행률 %, 남은 장수, 현재 파일명)을 알 수 없어 답답함.
- **해결 방안**:
  - **`ArchiveProgressManager` (싱글톤 상태 홀더)** 구축:
    ```kotlin
    data class ArchiveProgressState(
        val isCompressing: Boolean = false,
        val progressPercentage: Float = 0f,
        val currentFileName: String = "",
        val currentCount: Int = 0,
        val totalCount: Int = 0,
        val targetFolderName: String = "",
        val isMinimized: Boolean = false
    )
    ```
  - **실시간 진행률 팝업 다이얼로그**:
    - "ZIP 압축 진행 중"
    - "15 / 50장 (30%)"
    - 파일명: `IMG_20261007_01.jpg`
    - 부드러운 선형 프로그레스 바 (`LinearProgressIndicator`)
    - 버튼: `[백그라운드로 전환]` (클릭 시 `isMinimized = true`)
  - **하단 미니 플로팅 캡슐 바 (`MinimizedArchiveFloatingBar`)**:
    - 백그라운드로 전환 시, 팝업이 닫히고 화면 하단(네비게이션 바 위)에 세련된 캡슐 형태로 최소화되어 실시간 진행률 표시.
    - 사용자는 압축 중에도 다른 폴더 탐색, 스와이프 정리, 설정 등 앱을 자유롭게 이용 가능.
    - 미니 캡슐 바 클릭 시 다시 전체 팝업 다이얼로그로 복원.
    - 압축 완료 시: 햅틱 진동 + "ZIP 아카이브 생성 완료! (NN MB 절감)" 스낵바 표시 후 자동 종료.

### 1.3 폴더 전체 압축 시 빈 폴더 삭제 및 팟샤 폴더 이동 다이얼로그
- **현상**: 폴더의 모든 사진을 압축하고 원본 삭제를 선택했을 때, 갤러리에 0장짜리 빈 폴더나 ZIP 파일 하나만 덩그러니 남은 폴더가 잔존하여 갤러리가 지저분해짐.
- **해결 방안**:
  - 조건 판정: `deleteOriginal == true` AND (압축 대상 사진 수 >= 해당 폴더 전체 사진 수).
  - 압축 완료 후 다이얼로그 표시:
    - **제목**: "폴더 정리 및 아카이브 이동"
    - **본문**: "'{folderName}' 폴더의 모든 사진이 압축되었습니다. 빈 원본 폴더를 깔끔하게 삭제하고 생성된 ZIP 파일을 팟샤 전용 보관함('PocketShrink/Archives')으로 이동할까요?"
    - **선택지 1 (추천)**: `[팟샤 폴더로 이동 & 폴더 삭제]`
      - 생성된 ZIP 파일을 `/sdcard/PocketShrink/Archives/`로 이동.
      - 원본 빈 물리 디렉토리 삭제 (`targetDir.delete()`).
      - Room DB의 `folders` 테이블에서 해당 폴더 제거.
      - 토스트/스낵바: "'{folderName}' 폴더를 삭제하고 ZIP을 팟샤 보관함으로 옮겼습니다."
    - **선택지 2**: `[현재 위치 유지]`
      - 기존처럼 원본 폴더 경로에 ZIP을 남겨둠.

---

## 2. 계층별 세부 아키텍처 및 구현 설계

### 2.1 Core / Data 계층 (`android_core_dev`)
1. **`FolderDao.kt`**:
   - `FolderWithCountTuple`:
     ```kotlin
     data class FolderWithCountTuple(
         @Embedded val folder: FolderEntity,
         @ColumnInfo(name = "realtime_photo_count") val realtimePhotoCount: Int,
         @ColumnInfo(name = "realtime_total_size") val realtimeTotalSize: Long,
         @ColumnInfo(name = "latest_photo_uri") val latestPhotoUri: String?
     )
     ```
   - 쿼리:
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
   - `getAllFoldersFlow()`에서 이 튜플을 조회하여 `photoCount = realtimePhotoCount`, `totalSizeBytes = realtimeTotalSize`, `coverPhotoUri = latestPhotoUri ?: folder.coverPhotoUri`로 매핑하여 반환.

2. **`ArchiveProgressManager.kt`**:
   - 싱글톤 컴포넌트(`@Singleton`)로 주입.
   - `StateFlow<ArchiveProgressState>` 제공.
   - `updateProgress(current, total, fileName, percentage)`, `start(folderName, total)`, `finish()`, `setMinimized(boolean)` 메서드 제공.
   - `ArchiveRepositoryImpl.compressFolderPhotos` 내부 루프에서 `ArchiveProgressManager.updateProgress(...)` 직접 호출.

3. **`ArchiveRepository.kt` & `PhotoRepository.kt`**:
   - `moveArchiveToDedicatedFolder(archiveId: String): AppResult<Archive>` 구현:
     - ZIP 파일을 `Environment.getExternalStorageDirectory()/PocketShrink/Archives/`로 이동.
     - `archives` 테이블의 `absolute_path` 및 `bucket_id` 갱신.
   - `cleanupEmptyFolder(bucketId: String, folderName: String): AppResult<Unit>` 구현:
     - 물리 디렉토리가 비어있는지 확인 후 삭제, `folderDao.deleteFolderById(bucketId)` 호출.

### 2.2 UI / Feature 계층 (`android_ui_dev`)
1. **`ArchiveProgressDialog.kt`**:
   - Compose 다이얼로그 컴포넌트.
   - `ArchiveProgressState`를 관찰하여 모달 형태로 표출.
   - '백그라운드로 전환' 버튼 클릭 시 `ArchiveProgressManager.setMinimized(true)` 호출.
2. **`ArchiveFloatingMiniBar.kt`**:
   - Scaffold 하단(또는 전역 레이아웃)에 부유하는 컴포저블.
   - `isCompressing && isMinimized`일 때만 슬라이드 애니메이션으로 등장.
   - 미니 게이지 바 + 장수 카운트 + 클릭 시 다시 모달 다이얼로그 확장.
3. **`FolderCleanupConfirmDialog.kt`**:
   - 폴더 전수 압축 및 원본 삭제 완료 시 표출.
   - "팟샤 폴더로 이동 & 폴더 삭제" vs "현재 위치 유지" 선택.

---

## 3. 검증 계획 (Verification Plan)

1. **단위 테스트 (`FolderRealtimeSyncTest`, `ArchiveProgressManagerTest`)**:
   - 사진 삭제/보관 상태 변경 시 `getAllFolders()` Flow의 `photoCount`가 즉시 줄어드는지 검증.
   - `ArchiveProgressManager`의 `start`, `updateProgress`, `setMinimized`, `finish` 상태 전이 검증.
2. **UI 테스트 & `@Preview`**:
   - `ArchiveProgressDialog` 및 `ArchiveFloatingMiniBar`의 0%, 50%, 100% 렌더링 확인.
   - 폴더 정리 다이얼로그 UI 검증.
3. **전체 빌드 및 APK 검증**:
   - `./gradlew testDebugUnitTest` 100% 통과.
   - `./gradlew assembleDebug` 성공.
