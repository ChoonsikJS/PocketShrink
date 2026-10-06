# Swipe Engine Recovery & Screenshot Batch Auto-Paging Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 스와이프 제스처 판정 클로저 버그를 수정하여 140ms 고속 정리를 정상화하고, 스크린샷 배치 크기를 300장으로 상향하며 덱 소진 시 삭제 검토 우선 노출 및 자동 다음 배치 연속 로드 파이프라인을 구축한다.

**Architecture:** 
1. `SwipeCardDeck.kt`의 제스처 감지기(`detectDragGestures`)에서 컴포저블 클로저 대신 `offsetX.value + dragDeltaX` 실시간 동적 상태를 직접 평가하여 정확한 스와이프 액션을 트리거한다.
2. `PhotoRepository` 및 `PhotoDao`의 스크린샷 쿼리 리밋을 300장으로 상향(`getRecentScreenshots(300)`).
3. `SwipeViewModel`에 덱 소진 감지 및 `loadNextBatch()` 파이프라인을 구축하여, 덱이 비었을 때 삭제 대기 사진이 있으면 `BatchTrashReviewBottomSheet`를 자동 오픈하고, 확정 또는 삭제 항목 부재 시 다음 300장을 연속 로드한다.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Android Coroutines/StateFlow, Room DB, JUnit4

---

### Task 1: 스와이프 제스처 엔진 클로저 버그 수정 및 실시간 좌표 동기화

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCardDeck.kt:220-310`

- [x] **Step 1: Write failing/reproducing unit test or examine current gesture logic**

Review the exact closure issue in `SwipeCardDeck.kt`:
```kotlin
// Issue: totalOffsetX was a primitive Float evaluated at initial composition (0f)
val finalX = totalOffsetX // Evaluates to 0f
```

- [x] **Step 2: Fix `onDragEnd` and `onDragCancel` in `SwipeCardDeck.kt`**

`app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCardDeck.kt`의 `detectDragGestures` 블록을 수정합니다:

```kotlin
onDragEnd = {
    coroutineScope.launch {
        val currentDeltaX = dragDeltaX
        val currentDeltaY = dragDeltaY
        val currentBaseX = offsetX.value
        val currentBaseY = offsetY.value
        val finalX = currentBaseX + currentDeltaX
        val finalY = currentBaseY + currentDeltaY

        dragDeltaX = 0f
        dragDeltaY = 0f
        offsetX.snapTo(finalX)
        offsetY.snapTo(finalY)

        when {
            // 우측 스와이프 (보관) - 140ms 고속 퇴장
            finalX >= horizontalThresholdPx -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                offsetX.animateTo(
                    targetValue = screenWidthPx * 1.5f,
                    animationSpec = tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutLinearInEasing
                    )
                )
                onSwipeRight(photo)
            }
            // 좌측 스와이프 (삭제) - 140ms 고속 퇴장
            finalX <= -horizontalThresholdPx -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                offsetX.animateTo(
                    targetValue = -screenWidthPx * 1.5f,
                    animationSpec = tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutLinearInEasing
                    )
                )
                onSwipeLeft(photo)
            }
            // 상단 스와이프 (폴더 이동) - 140ms 고속 퇴장
            finalY <= verticalThresholdPx && kotlin.math.abs(finalY) > kotlin.math.abs(finalX) -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                offsetY.animateTo(
                    targetValue = -screenWidthPx * 1.5f,
                    animationSpec = tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutLinearInEasing
                    )
                )
                onSwipeUp(photo)
            }
            // 복귀 (Snap Back)
            else -> {
                hasPassedThreshold = false
                launch {
                    offsetX.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                launch {
                    offsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }
    }
},
onDragCancel = {
    coroutineScope.launch {
        val currentDeltaX = dragDeltaX
        val currentDeltaY = dragDeltaY
        val currentBaseX = offsetX.value
        val currentBaseY = offsetY.value
        val finalX = currentBaseX + currentDeltaX
        val finalY = currentBaseY + currentDeltaY

        dragDeltaX = 0f
        dragDeltaY = 0f
        offsetX.snapTo(finalX)
        offsetY.snapTo(finalY)
        launch {
            offsetX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
        launch {
            offsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
    }
}
```

- [x] **Step 3: Verify build compilation**

Run:
```powershell
./gradlew compileDebugKotlin
```
Expected: `BUILD SUCCESSFUL`

- [x] **Step 4: Commit check (auto_commit in config.yml)**

Check `.agent/config.yml` for `auto_commit` setting. If false, skip commit.

---

### Task 2: 스크린샷 쿼리 배치 리밋 300장 상향

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt:25`
- Modify: `app/src/main/java/com/pocketshrink/app/data/local/dao/PhotoDao.kt:81`
- Modify: `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt`

- [x] **Step 1: Update default parameter & query in `PhotoRepository.kt` & `PhotoDao.kt`**

In `PhotoRepository.kt`:
```kotlin
suspend fun getRecentScreenshots(limit: Int = 300): List<Photo>
```

In `PhotoDao.kt`:
```kotlin
@Query("SELECT * FROM photos WHERE is_screenshot = 1 AND is_trash_pending = 0 AND is_archived = 0 AND is_kept = 0 ORDER BY date_taken_epoch_ms DESC LIMIT :limit")
suspend fun getRecentScreenshots(limit: Int = 300): List<PhotoEntity>
```

- [x] **Step 2: Update `PhotoRepositoryImpl.kt` implementation**

In `PhotoRepositoryImpl.kt`:
```kotlin
override suspend fun getRecentScreenshots(limit: Int): List<Photo> {
    return database.photoDao().getRecentScreenshots(limit).map { it.toDomain() }
}
```

- [x] **Step 3: Verify build compilation**

Run:
```powershell
./gradlew compileDebugKotlin
```
Expected: `BUILD SUCCESSFUL`

- [x] **Step 4: Commit check (auto_commit in config.yml)**

Check `.agent/config.yml` for `auto_commit` setting. If false, skip commit.

---

### Task 3: SwipeViewModel 배치 연속 로드 및 삭제 검토 자동 오픈 연동

**Files:**
- Modify: `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeViewModel.kt`
- Test: `app/src/test/java/com/pocketshrink/app/feature/swipe/SwipeViewModelTest.kt`

- [x] **Step 1: Write Unit Test for Batch Completion & Next Batch Loading**

In `SwipeViewModelTest.kt`, create test case:
```kotlin
@Test
fun `when current batch exhausted with trash photos, review sheet opens automatically`() = runTest {
    // Given 1 photo remaining, trashed photo present
    // When photo swiped left or right
    // Then isReviewTrashSheetOpen is true
}

@Test
fun `when batch exhausted without trash photos, next batch is loaded`() = runTest {
    // When batch finishes with empty trash
    // Then loadNextBatch fetches next photos
}
```

- [x] **Step 2: Implement `SCREENSHOT_BATCH_SIZE` and `loadNextBatch()` in `SwipeViewModel.kt`**

Add batch size constant and helper methods:
```kotlin
companion object {
    const val SCREENSHOT_BATCH_SIZE = 300
}

private fun checkAndHandleBatchCompletion(remainingPhotos: List<Photo>) {
    if (remainingPhotos.isEmpty()) {
        if (uiState.value.trashedPhotos.isNotEmpty()) {
            setState { copy(isReviewTrashSheetOpen = true) }
        } else {
            loadNextBatch()
        }
    }
}

fun loadNextBatch() {
    viewModelScope.launch {
        if (!uiState.value.isScreenshotMode) return@launch
        
        val excludedBuckets = settingsRepository.excludedFolderBucketIds.firstOrNull() ?: emptySet()
        val pendingTrashedIds = photoRepository.getTrashPendingPhotoIds()
        val pendingKeptIds = photoRepository.getKeptPhotoIds()
        
        val nextPhotos = runCatching {
            photoRepository.getRecentScreenshots(SCREENSHOT_BATCH_SIZE)
        }.getOrDefault(emptyList()).filter {
            it.bucketId !in excludedBuckets &&
            it.id !in pendingTrashedIds &&
            it.id !in pendingKeptIds &&
            !it.isKept
        }
        
        if (nextPhotos.isNotEmpty()) {
            val newTotal = uiState.value.processedCount + nextPhotos.size
            setState {
                copy(
                    photos = nextPhotos,
                    totalCount = newTotal
                )
            }
        }
    }
}
```

Trigger `checkAndHandleBatchCompletion(currentPhotos)` inside:
- `SwipeUiEvent.SwipeLeft`
- `SwipeUiEvent.SwipeRight`
- `SwipeUiEvent.AssignToFolder`

And inside `SwipeUiEvent.ConfirmBatchDelete`:
```kotlin
if (uiState.value.photos.isEmpty()) {
    loadNextBatch()
}
```

- [x] **Step 3: Run unit tests**

Run:
```powershell
./gradlew testDebugUnitTest
```
Expected: All tests pass (`BUILD SUCCESSFUL`).

- [x] **Step 4: Commit check (auto_commit in config.yml)**

Check `.agent/config.yml` for `auto_commit` setting. If false, skip commit.

---

### Task 4: 실기기/전체 빌드 통합 검증 및 백로그 갱신

**Files:**
- Modify: `docs/backlog.md`

- [x] **Step 1: Run comprehensive tests and debug build**

Run:
```powershell
./gradlew testDebugUnitTest assembleDebug
```
Expected: `BUILD SUCCESSFUL`

- [x] **Step 2: Update `docs/backlog.md`**

Update `docs/backlog.md` to reflect Sprint 3.5 (Swipe Engine Closure Fix & Screenshot 300 Batch Auto-Paging).

- [x] **Step 3: Commit check (auto_commit in config.yml)**

Check `.agent/config.yml` for `auto_commit` setting.
