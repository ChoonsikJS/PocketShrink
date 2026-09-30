# Tesla Style Rework, Archive Auto-Backup & Gesture Stabilization Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix folder/album swipe photo loading bugs, implement auto-backup for archives when deleting folders with restoration options, create a dedicated right-sliding archive screen, refine swipe UI (reordered buttons, category/counter header, removed refresh), apply Tesla-style pitch black/dark gray theme with compact heights, and handle empty group cleanup with folder deletion prompts.

**Architecture:** MVI architecture with Clean Architecture layers. Room queries in `PhotoDao` are updated to match on both bucket_id and bucket_name without filtering out previously kept photos during folder-specific sessions. `PhotoRepositoryImpl` and `ArchiveRepositoryImpl` are enhanced with a safety backup pipeline to `/sdcard/pocketshrink/backup_archive/`. Jetpack Compose themes and screens are refactored for Tesla dark aesthetics, compact minimalist heights, and enhanced navigation flows.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Navigation Compose, Room DB, Zip4j, Hilt DI, Coroutines & Flow.

---

### Task 1: Fix Folder/Album Swipe Photo Loading in DAO & ViewModel

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/data/local/dao/PhotoDao.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeViewModel.kt`
- Test: `app/src/test/java/com/pocketshrink/app/core/zip/ZipArchiveNamingUtilsTest.kt`

- [ ] **Step 1: Update PhotoDao to query photos by bucketId OR bucketName and remove is_kept = 0 filter for folder-specific queries**

Update `PhotoDao.kt`:
```kotlin
@Query("SELECT * FROM photos WHERE (bucket_id = :bucketId OR bucket_name = :folderName) AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC LIMIT :limit")
suspend fun getRecentActivePhotosByBucket(bucketId: String, folderName: String? = null, limit: Int = 150): List<PhotoEntity>
```

- [ ] **Step 2: Update PhotoRepository & PhotoRepositoryImpl**

Pass `folderName: String? = null` through `PhotoRepository.getRecentActivePhotosByBucket(bucketId: String, folderName: String? = null, limit: Int = 150)`.

- [ ] **Step 3: Update SwipeViewModel to pass currentBucketName and not exclude previously kept photos when cleaning a specific folder**

In `SwipeViewModel.kt`:
```kotlin
currentBucketId != null -> {
    val bucketPhotos = runCatching {
        photoRepository.getRecentActivePhotosByBucket(currentBucketId!!, currentBucketName, 150)
    }.getOrDefault(emptyList())
    bucketPhotos to "${currentBucketName ?: "폴더"} 정리"
}
```
And make sure `pendingKeptIds` only filters out photos kept within the active session, not all historically kept photos.

- [ ] **Step 4: Run unit tests to verify compilation and tests pass**

Run: `.\gradlew testDebugUnitTest`
Expected: 0 failures.

- [ ] **Step 5: Commit changes**

Check `.agent/config.yml` for `auto_commit` setting.
If `auto_commit: true`:
```bash
git add app/src/main/java/com/pocketshrink/app/data/local/dao/PhotoDao.kt app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeViewModel.kt
git commit -m "fix: resolve folder and album swipe photo loading by matching bucketId/name and removing is_kept filter"
```

---

### Task 2: Implement Archive Auto-Backup on Folder Deletion and Restore Options

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerViewModel.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt`

- [ ] **Step 1: Add auto-backup pipeline in PhotoRepositoryImpl.deleteFolder**

Before deleting a folder:
1. Scan the folder directory for `.zip` files.
2. If `.zip` files exist, move them to `/sdcard/pocketshrink/backup_archive/`.
3. Update `ArchiveEntity` in Room DB with new `archivePath` and bucket ID `"backup_archive"`.
4. Return `FolderDeleteResult(isDeleted = true, backedUpArchiveNames = listOf(...))`.

- [ ] **Step 2: Add backup notification dialog in UI**

When `backedUpArchiveNames` is not empty, display alert dialog:
`"폴더 내 ${names.joinToString(", ")} 이 자동으로 백업 되었습니다. 여전히 pocketshrink는 소중한 사진을 간직하고 있어요."`

- [ ] **Step 3: Add 2-Way Restore Dialog (Original folder vs New custom folder)**

When unzipping a backup archive, provide:
- "기존 폴더에 압축 풀기"
- "새 폴더(앨범)을 만들어 압축 풀기" (TextField for folder name).

- [ ] **Step 4: Verify compilation and tests**

Run: `.\gradlew testDebugUnitTest`
Expected: 0 failures.

- [ ] **Step 5: Commit changes**

```bash
git add app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerViewModel.kt app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt
git commit -m "feat: implement archive auto-backup on folder deletion and 2-way restore dialog"
```

---

### Task 3: Dedicated Archive Screen with Right-Slide Navigation

**Files:**
- Create: `app/src/main/java/com/pocketshrink/app/feature/archive/ArchiveListScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/navigation/PocketShrinkNavHost.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt`

- [ ] **Step 1: Create ArchiveListScreen**

Create a clean, dedicated screen:
- TopAppBar with title `"압축 보관함"`, sub-caption `"총 ${archives.size}개 · ${savedBytesFormatted} 절감"`.
- Back button to navigate back.
- List of archives with uncompress, share, and delete actions.

- [ ] **Step 2: Add Screen.ArchiveList route in PocketShrinkNavHost with slide transition**

Add slideInHorizontally from right / slideOutHorizontally to right transitions.

- [ ] **Step 3: Connect StackedArchiveBanner in FolderOrganizerScreen to navigate to Screen.ArchiveList**

- [ ] **Step 4: Verify compilation and tests**

Run: `.\gradlew testDebugUnitTest`
Expected: 0 failures.

- [ ] **Step 5: Commit changes**

```bash
git add app/src/main/java/com/pocketshrink/app/feature/archive/ArchiveListScreen.kt app/src/main/java/com/pocketshrink/app/navigation/PocketShrinkNavHost.kt app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt
git commit -m "feat: add dedicated ArchiveListScreen with right-slide transition"
```

---

### Task 4: Swipe Screen Refinement & Bottom Actions Reordering

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCleanupScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCardDeck.kt`

- [ ] **Step 1: Remove refresh button from SwipeCleanupScreen TopAppBar**

Keep refresh only in `CleanupHubScreen`.

- [ ] **Step 2: Add Center Category Title & Current/Total Counter in TopAppBar**

Center aligned:
- Title: Category name (e.g. `Camera`, `2026년 9월`, `최근 사진`, `스크린샷`).
- Subtitle: `${processedCount}/${totalCount}` (e.g. `1/8`) in small gray text.

- [ ] **Step 3: Reorder bottom 4 action buttons to: [Delete] -> [Undo] -> [Move] -> [Keep]**

1. Delete (`VividCoral`)
2. Undo (Subtle Gray / Purple)
3. Move (`CyberAmber` / `DeepAmethyst`)
4. Keep (`CleanMint`)

- [ ] **Step 4: Verify compilation and tests**

Run: `.\gradlew testDebugUnitTest`
Expected: 0 failures.

- [ ] **Step 5: Commit changes**

```bash
git add app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCleanupScreen.kt app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCardDeck.kt
git commit -m "refactor: update swipe screen top bar category counter and reorder bottom actions to delete-undo-move-keep"
```

---

### Task 5: Tesla-Style Minimalist Theme, Compact Heights, Album Tab & ✕ Placeholder

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/ui/theme/Color.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/ui/theme/Theme.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/navigation/PocketShrinkNavHost.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/hub/CleanupHubScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt`

- [ ] **Step 1: Update Color.kt & Theme.kt for Tesla App aesthetics**

Pitch Black (`#000000`, `#09090B`), Charcoal Gray (`#121214`, `#1C1C1E`), Outline (`#27272A`), OnSurface (`#F4F4F5`), OnSurfaceVariant (`#8E8E93`). Retain point colors for Keep/Delete/Move.

- [ ] **Step 2: Reduce TopAppBar and BottomBar height and paddings for minimalist look**

Compact TopAppBars and slim NavigationBar.

- [ ] **Step 3: Rename 2nd tab to 'Album' in PocketShrinkNavHost**

Screen title and bottom bar item labeled `"Album"`.

- [ ] **Step 4: Replace empty folder thumbnail folder icon with thin gray '✕'**

In `FolderOrganizerScreen` and `CleanupHubScreen`, replace `Icons.Default.Folder` when `coverPhotoUri == null` with thin gray `Icons.Default.Close` (`✕`).

- [ ] **Step 5: Verify compilation and tests**

Run: `.\gradlew testDebugUnitTest`
Expected: 0 failures.

- [ ] **Step 6: Commit changes**

```bash
git add app/src/main/java/com/pocketshrink/app/ui/theme/ app/src/main/java/com/pocketshrink/app/navigation/PocketShrinkNavHost.kt app/src/main/java/com/pocketshrink/app/feature/hub/CleanupHubScreen.kt app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt
git commit -m "style: apply Tesla minimalist theme, compact heights, Album tab title, and thin X empty folder icon"
```

---

### Task 6: 0-Photo Swipe Defense & Empty Folder Deletion Prompt

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/hub/CleanupHubScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/hub/CleanupHubViewModel.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt`
- Modify: `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerViewModel.kt`

- [ ] **Step 1: Check photo count before navigating to swipe cleanup**

If photo count is 0:
- For general categories (recent/monthly): show snackbar "정리할 사진이 없습니다."
- For folders/albums: prompt confirmation dialog: "이 폴더에는 사진이 없습니다. 폴더를 삭제하시겠습니까?"

- [ ] **Step 2: Connect folder deletion with archive auto-backup**

When user confirms deletion of empty folder, trigger `deleteFolder(bucketId)` which automatically backs up any archive inside it and alerts user.

- [ ] **Step 3: Verify compilation and tests**

Run: `.\gradlew testDebugUnitTest`
Expected: 0 failures.

- [ ] **Step 4: Commit changes**

```bash
git add app/src/main/java/com/pocketshrink/app/feature/hub/ app/src/main/java/com/pocketshrink/app/feature/folder/
git commit -m "feat: guard against 0-photo swipe and prompt empty folder deletion with archive auto-backup"
```

---

### Task 7: Full End-to-End Emulator Verification (`code-reviewer`)

**Files:**
- Verify with ADB and Emulator:
  - Folder swipe photo display
  - Archive auto-backup on folder deletion
  - Dedicated Archive screen
  - Swipe UI (counter, category, reordered buttons)
  - Tesla minimalist dark theme & compact heights
  - Empty folder ✕ icon & 0-photo prompt

- [ ] **Step 1: Run assembleDebug and testDebugUnitTest**
- [ ] **Step 2: Deploy APK to emulator and verify each scenario**
- [ ] **Step 3: Capture evidence screenshots and save to artifacts**
- [ ] **Step 4: Update backlog and report to user**
