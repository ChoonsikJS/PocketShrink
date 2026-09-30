# 사진 정리/정리함/아카이브 UI 및 기능 개선 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 사용자 검토 피드백 8개 항목(새 폴더 생성 이동, 3단 네비게이션 재편성, '정리함' 박스 아이콘, 폴더 상세 열람 화면, B안 ZIP 게이지 바, 실시간 사진 스캔 및 스크린샷 탭 새로고침)을 완벽 구현 및 검증한다.

**Architecture:** Android Jetpack Compose + Clean Architecture (Data-Domain-Presentation MVI)를 따르며, MediaStore Scoped Storage와 Room DB를 동기화하고 단방향 데이터 흐름(UDF)으로 UI 상태를 갱신한다.

**Tech Stack:** Kotlin 2.0, Jetpack Compose Material 3, Hilt, Room, Navigation Compose, Coil, Zip4j.

---

### Task 1: MediaStoreScanner 실시간 스캔 & 한글 스크린샷/날짜 폴백 보강

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/data/mediastore/MediaStoreScanner.kt`

- [ ] **Step 1: Write unit test or verification logic for scanner improvements**
Verify that `MediaStoreScanner` handles `date_taken == 0` by falling back to `date_added * 1000L` and recognizes `"스크린샷"` in Korean.

- [ ] **Step 2: Update `PROJECTION` and parsing in `MediaStoreScanner.kt`**
Add `MediaStore.Images.Media.DATE_ADDED` to projection. Fallback `dateTaken` if 0. Include Korean `"스크린샷"` in `isScreenshot`.

- [ ] **Step 3: Run `./gradlew test` to verify build integrity**
Run: `./gradlew test`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Check `auto_commit` and commit**
Check `.agent/config.yml` for `auto_commit`. If true, commit changes.

---

### Task 2: PhotoDao & PhotoRepository 폴더별 사진 조회 및 폴더 이동 메서드 추가

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/data/local/dao/PhotoDao.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt`

- [ ] **Step 1: Add DAO queries in `PhotoDao.kt`**
Add:
```kotlin
@Query("SELECT * FROM photos WHERE bucket_id = :bucketId AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
fun getPhotosByBucketFlow(bucketId: String): Flow<List<PhotoEntity>>

@Query("UPDATE photos SET bucket_id = :newBucketId, bucket_name = :newBucketName WHERE media_store_id = :photoId")
suspend fun updatePhotoBucket(photoId: Long, newBucketId: String, newBucketName: String)
```

- [ ] **Step 2: Expose methods in `PhotoRepository` interface and implement in `PhotoRepositoryImpl`**
Add `getPhotosByBucket(bucketId: String): Flow<List<Photo>>` and `movePhotoToBucket(photoId: Long, newBucketId: String, newBucketName: String): AppResult<Unit>`.

- [ ] **Step 3: Run `./gradlew test` to verify**
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Check `auto_commit` and commit**

---

### Task 3: B안 ZIP 아카이브 게이지 바 (`ZipArchiveBar.kt`) 신규 구현

**Files:**
- Create: `app/src/main/java/com/pocketshrink/app/feature/archive/ZipArchiveBar.kt`

- [ ] **Step 1: Implement `ZipArchiveBar` Composable adhering strictly to B안**
Layout specs:
- Height ~80dp, `ArchiveCardShape (16dp)`, container `surfaceVariant`
- Top row: `📦 ${archive.fileName}` (15sp, Bold) + `${archive.formattedRatioPercentage} 절감` CleanMint 뱃지
- Middle: 5dp gradient progress bar (`DeepAmethyst` to `CleanMint`)
- Bottom row: `${archive.itemCount}장 보관` (left) + `${compressedSize} (원본 ${originalSize})` (right)
- **Zero other emojis** (📸, 💾, 🎉 removed completely).

- [ ] **Step 2: Add `@Preview` to `ZipArchiveBar.kt`**
Provide dark and light previews with sample data.

- [ ] **Step 3: Run `./gradlew test` to verify**
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Check `auto_commit` and commit**

---

### Task 4: 새 폴더 생성 다이얼로그 및 `QuickFolderAssignSheet` 연동

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/QuickFolderAssignSheet.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeViewModel.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCleanupScreen.kt`

- [ ] **Step 1: Add `NewFolderDialog` to `QuickFolderAssignSheet.kt`**
State `var isCreateDialogOpen by remember { mutableStateOf(false) }`.
When `+ 새 폴더 만들어 이동` is clicked, show AlertDialog with OutlinedTextField for folder name.
On confirm, invoke `onCreateNewFolder(newFolderName)`.

- [ ] **Step 2: Update `SwipeViewModel.kt` to handle `CreateNewFolderAndAssign`**
Add event: `SwipeUiEvent.CreateNewFolderAndAssign(folderName: String, photo: Photo)`.
ViewModel creates folder entity, updates photo bucket via repository, and creates an `UndoRecord`.

- [ ] **Step 3: Run `./gradlew test` to verify**
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Check `auto_commit` and commit**

---

### Task 5: '정리함' 명칭 변경 & 폴더 상세 열람 화면 (`FolderDetailScreen`) 구현

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt`
- Create: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderDetailViewModel.kt`
- Create: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderDetailScreen.kt`

- [ ] **Step 1: Update `FolderOrganizerScreen.kt` titles**
Change "스마트 앨범 보관함" to "정리함".
Wire up `onFolderClick` to emit `FolderOrganizerUiSideEffect.NavigateToFolderDetail(folder.bucketId, folder.bucketName)`.

- [ ] **Step 2: Implement `FolderDetailViewModel.kt`**
Load photos for `bucketId` and query archives in this folder. Manage multi-selection for photos. Provide `ZipArchiveBottomSheet` trigger.

- [ ] **Step 3: Implement `FolderDetailScreen.kt`**
TopAppBar with folder name, photo count, back button, and `📦 선택 압축` CTA.
Top section: list of `ZipArchiveBar` if archives exist in this bucket.
Main section: Grid of photos with multi-select checkbox indicators.

- [ ] **Step 4: Run `./gradlew test` to verify**
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Check `auto_commit` and commit**

---

### Task 6: 스크린샷 정리 탭 분리 & TopAppBar 새로고침(`Refresh`) 버튼 구현

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCleanupScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeViewModel.kt`

- [ ] **Step 1: Support CleanupMode in `SwipeViewModel.kt`**
`CleanupMode.ALL_PHOTOS` vs `CleanupMode.SCREENSHOTS`.
Implement `refreshPhotos()` which calls `photoRepository.syncMediaStore()` and re-queries photos.

- [ ] **Step 2: Update TopAppBar in `SwipeCleanupScreen.kt`**
For screenshot mode: Replace back button with `Icons.Default.Refresh`.
Clicking triggers `SwipeUiEvent.RefreshPhotos`.

- [ ] **Step 3: Run `./gradlew test` to verify**
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Check `auto_commit` and commit**

---

### Task 7: 3단 하단 네비게이션(B안: `[정리함]` - `[전체 정리]` - `[스크린샷]`) 및 메인 연동

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/navigation/PocketShrinkNavHost.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/MainActivity.kt`

- [ ] **Step 1: Define `bottomNavItems` with B안 order & Box icon**
```kotlin
data object FolderOrganizer : Screen("folder_organizer", "정리함", Icons.Filled.Inventory2, Icons.Outlined.Inventory2)
data object SwipeAll : Screen("swipe_all", "전체 정리", Icons.Filled.Style, Icons.Outlined.Style)
data object SwipeScreenshots : Screen("swipe_screenshots", "스크린샷", Icons.Filled.Screenshot, Icons.Outlined.Screenshot)
```
Add `Screen.FolderDetail` route (`"folder_detail/{bucketId}?name={name}"`).

- [ ] **Step 2: Update `MainActivity.kt` permission callback**
When storage permissions are granted, trigger background sync immediately.

- [ ] **Step 3: Connect all routes in `PocketShrinkNavHost.kt`**
Connect `FolderDetailScreen` and `ZipViewerScreen`.

- [ ] **Step 4: Run `./gradlew test assembleDebug` to verify complete build**
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Verify on running Pixel 7 Pro device/emulator**
Launch and verify with `adb shell dumpsys window` and screenshot check.

- [ ] **Step 6: Check `auto_commit` and commit**
