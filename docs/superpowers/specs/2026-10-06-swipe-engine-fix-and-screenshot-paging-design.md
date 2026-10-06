# 📋 Design Spec: Swipe Gesture Engine Recovery & Screenshot Batch Auto-Paging

- **날짜**: 2026-10-06
- **작성자**: PocketShrink Multi-Agent Team (`scrum_secretary`, `android_ui_dev`, `android_core_dev`)
- **상태**: 승인 완료 (User Approved)
- **주제**: 스와이프 제스처 판정 클로저 버그 해결 및 스크린샷 300장 배치 자동 페이징 파이프라인 구축

---

## 1. 배경 및 문제 정의 (Context & Problem Statement)

### 1.1 스와이프 제스처 먹통 버그 (Critical Bug)
- **현상**: 스와이프 정리 화면에서 사진 카드를 좌/우/위로 드래그해도 카드가 손을 떼는 순간 무조건 중앙으로 튕겨 돌아오며(Snap Back), 삭제/보관/이동 이벤트가 단 1회도 발생하지 않음.
- **원인 분석**:
  - `SwipeCardDeck.kt`에서 `totalOffsetX`를 `val totalOffsetX = offsetX.value + dragDeltaX`로 컴포저블 스코프에서 평가함.
  - `pointerInput(photo.id)` 내부의 `onDragEnd` 코루틴 블록이 컴포지션 시점의 원시 `Float` 값(`0.0f`)을 클로저로 캡처함.
  - 드래그를 아무리 멀리 해도 `finalX`가 항상 `0.0f`로 평가되어 `when` 절의 임계치 조건을 만족하지 못하고 무조건 `else` (Snap Back) 블록을 실행함.

### 1.2 스크린샷 150장 리밋 및 세션 종료 UX 한계
- **현상**:
  - 기존 150장 리밋은 대량 스크린샷 보유 사용자에게 세션이 너무 짧음.
  - 150장을 모두 정리했을 때 남은 스크린샷이 기기에 여전히 수백 장 존재함에도 불구하고 `"정리할 사진이 없습니다! 🎉"` 화면으로 단절되어 추가 정리를 계속할 수 없음.

---

## 2. 해결 목표 및 요구사항 (Goals & Requirements)

1. **스와이프 제스처 엔진 완벽 복구**:
   - `onDragEnd` 시점에 동적 상태(`offsetX.value + dragDeltaX`)를 직접 계산하여 정확한 `finalX`, `finalY` 산출.
   - 140ms 고속 퇴장 모션(`FastOutLinearInEasing`) 및 햅틱 진동 정상 발동 보장.
   - 탭(풀스크린 뷰어 열기)과 드래그의 깔끔한 공존 유지.
2. **스크린샷 300장 배치 상향**:
   - 한 세션의 처리 단위를 150장에서 **300장**으로 상향 (`BATCH_SIZE = 300`).
3. **배치 완료 시 삭제 검토 우선 & 자동 다음 배치 로드 (Continuous Flow)**:
   - 현재 덱(300장)이 모두 소진되었을 때:
     - `trashedPhotos.isNotEmpty()`인 경우: 자동으로 `BatchTrashReviewBottomSheet`를 노출하여 사용자가 삭제를 확정하도록 유도.
     - 사용자가 삭제 확정(`ConfirmBatchDelete`)을 완료하거나 삭제 대기 항목이 없는 경우: 즉시 백그라운드 쿼리를 통해 다음 300장(`loadNextBatch()`)을 자동으로 덱에 보충.
     - 기기 내 전체 미정리 스크린샷이 정말 0장이 되었을 때만 최종 완료 화면(`EmptyDeckPlaceholder`) 표시.

---

## 3. 세부 설계 (Detailed Design)

### 3.1 SwipeCardDeck 제스처 엔진 개선 (`SwipeCardDeck.kt`)
- `dragDeltaX`, `dragDeltaY`를 `mutableFloatStateOf(0f)`로 유지하되, `onDragEnd`에서 아래와 같이 실시간 동적 상태를 직접 평가:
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
              finalX >= horizontalThresholdPx -> {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  offsetX.animateTo(
                      targetValue = screenWidthPx * 1.5f,
                      animationSpec = tween(140, easing = FastOutLinearInEasing)
                  )
                  onSwipeRight(photo)
              }
              finalX <= -horizontalThresholdPx -> {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  offsetX.animateTo(
                      targetValue = -screenWidthPx * 1.5f,
                      animationSpec = tween(140, easing = FastOutLinearInEasing)
                  )
                  onSwipeLeft(photo)
              }
              finalY <= verticalThresholdPx && abs(finalY) > abs(finalX) -> {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  offsetY.animateTo(
                      targetValue = -screenWidthPx * 1.5f,
                      animationSpec = tween(140, easing = FastOutLinearInEasing)
                  )
                  onSwipeUp(photo)
              }
              else -> {
                  // Snap back to 0f
                  launch { offsetX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
                  launch { offsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
              }
          }
      }
  }
  ```

### 3.2 SwipeViewModel 배치 페이징 및 자동 검토 흐름 (`SwipeViewModel.kt`)
1. **상수 정의**:
   - `const val SCREENSHOT_BATCH_SIZE = 300`
2. **덱 소진 시 핸들링 (`checkAndHandleBatchCompletion()`)**:
   - `onEvent(SwipeLeft)` / `onEvent(SwipeRight)` / `onEvent(SwipeUp)` 실행 후 남은 `currentPhotos.isEmpty()` 감지:
     - 만약 `trashedPhotos.isNotEmpty()`라면:
       - `setState { copy(isReviewTrashSheetOpen = true) }` 자동 오픈.
     - 만약 `trashedPhotos.isEmpty()`라면:
       - `loadNextBatch()` 즉시 호출.
3. **삭제 확정 후 자동 로드 연동**:
   - `onEvent(ConfirmBatchDelete)` 완료 직후, `loadNextBatch()` 호출하여 다음 300장 로드.
4. **`loadNextBatch()` 구현**:
   - DB에서 `isKept = false`, `isTrashPending = false` 조건으로 다음 300장의 스크린샷 쿼리.
   - 만약 쿼리 결과 사진이 있다면:
     - `photos`를 새 리스트로 갱신하고 `totalCount` 누적 업데이트.
   - 만약 쿼리 결과도 0장이라면:
     - `photos = emptyList()` 유지 (자연스럽게 `EmptyDeckPlaceholder` 표출).

---

## 4. 검증 기준 (Verification Criteria)

1. **제스처 동작 검증**:
   - 좌측/우측/상단 스와이프 시 140ms 안에 부드럽게 퇴장하고 해당 액션(`SwipeLeft`, `SwipeRight`, `SwipeUp`)이 정확히 1회 실행되는지 확인.
   - 화면 중앙에서 살짝만 움직였다 놓았을 때 0f로 탄성 있게 복귀(Snap Back)하는지 확인.
   - 탭 시 전체화면 사진 뷰어가 정상 오픈되는지 확인.
2. **스크린샷 300장 및 연속 배치 검증**:
   - 스크린샷 정리 모드 진입 시 최대 300장이 덱에 로드되는지 확인.
   - 덱의 마지막 카드를 넘겼을 때 삭제 대기 사진이 있으면 바텀시트가 자동 오픈되는지 확인.
   - 삭제 확정 후 다음 스크린샷 300장이 덱에 자동으로 채워지는지 확인.
3. **전체 단위 테스트 통과**:
   - `./gradlew testDebugUnitTest` 전수 성공 확인.
