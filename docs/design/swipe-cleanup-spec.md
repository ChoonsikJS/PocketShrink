# 🃏 Swipe Cleanup Interaction Spec: 틴더 스타일 초고속 사진 정리

본 문서는 **PocketShrink (SideSnap)**의 핵심 사용자 경험인 **틴더 스타일 사진 스와이프 덱(Tinder-style Swipe Deck)**의 인터랙션, 수학적 변형 공식, 방향별 시각 피드백, 1-Tap Undo 및 배치 삭제 완료 절차를 정의한 상세 UI/UX 명세서입니다.

---

## 1. 개요 및 UX 목표

- **핵심 목표**: 한 손 엄지손가락 조작만으로 장당 0.5초 이내에 [삭제 / 보관 / 폴더 분류]를 결정하는 무자극·초고속 인터랙션 제공.
- **인지 부하 최소화**:
  - 화면에는 오직 **현재 결정할 1장의 사진**에만 시선을 집중시키고, 다음 사진은 살짝 드러나도록 3D 카드 덱 스택으로 구성.
  - 드래그 거리에 비례한 명확한 컬러 오버레이와 햅틱으로 사용자가 손을 놓기 전에 결과를 100% 예측 가능하도록 지원.
  - 실수에 대한 불안을 제거하기 위해 직관적인 **1-Tap Undo 플로팅 바**를 상시 지원.

---

## 2. 화면 구조 및 레이아웃 (Layout & ASCII Wireframe)

```
+--------------------------------------------------------------+
| [<-]  스크린샷 정리 (Screenshots)       [ 32 / 120 ]   [⚙️]   | <- TopAppBar
| ======------------------------------------------------------ | <- Linear Progress (26%)
+--------------------------------------------------------------+
|                                                              |
|        +--------------------------------------------+        |
|        | [Stack Card 2] scale: 0.88, offset: +32dp  |        |
|      +------------------------------------------------+      |
|      | [Stack Card 1] scale: 0.94, offset: +16dp      |      |
|    +----------------------------------------------------+    |
|    |                                                    |    |
|    |  🌟 TOP ACTIVE CARD (Index 0)                      |    |
|    |  • Drag, Rotation (+-22 deg), Scale 1.0           |    |
|    |  • Dynamic Direction Overlay (Green/Red/Blue)      |    |
|    |                                                    |    |
|    |  [ 메인 사진 이미지 (Coil 고화질 로드) ]          |    |
|    |                                                    |    |
|    |  ------------------------------------------------  |    |
|    |  IMG_20260928_1420.jpg       8.4 MB · 2026.09.28  |    |
|    +----------------------------------------------------+    |
|                                                              |
|          +-----------------------------------------+         |
|          | ↩️ 1장 삭제됨   [====== 5s =====]  [취소]|         | <- 1-Tap Undo Bar
|          +-----------------------------------------+         |
|                                                              |
|    [ ↩️ ]         [ 🗑️ ]         [ 📁 ]         [ 💚 ]      | <- Quick Action Bar
|   되돌리기         삭제          폴더지정         보관       |
|    (48dp)         (60dp)         (48dp)         (60dp)       |
+--------------------------------------------------------------+
```

### 컴포저블 계층 구조 (Compose Tree)
```
SwipeCleanupScreen
├── CleanupTopBar (Title, SessionProgress, Settings)
├── Box (Main Content Area)
│   ├── CardStackDeck (3단 스택)
│   │   ├── SwipeablePhotoCard (Index 2 - Background)
│   │   ├── SwipeablePhotoCard (Index 1 - Next)
│   │   └── SwipeablePhotoCard (Index 0 - Active Draggable)
│   │       ├── AsyncImage (Coil)
│   │       ├── CardMetadataOverlay (파일명, 용량, 촬영일)
│   │       └── SwipeFeedbackOverlay (Left/Right/Up 시각 피드백)
│   ├── UndoFloatingBar (AnimatedVisibility, 슬라이드 업)
│   └── BottomActionBar (4개 터치 액션 버튼)
```

---

## 3. 카드 스택 3D 배치 및 변형 공식 (Math & Transforms)

덱에 쌓인 카드는 최대 3장만 메모리에 렌더링하여 Compose 성능(60fps)을 보장합니다.  
최상단 카드가 드래그될 때 하위 카드들이 자연스럽게 위로 솟아오르는 유기적인 연출을 적용합니다.

### 3.1 상태 파라미터 및 정규화 계수
- 화면 너비: `screenWidth`
- 현재 드래그 오프셋: `dragOffset: Offset (x, y)`
- 드래그 진행률: `dragProgress = (abs(dragOffset.x) / horizontalThreshold).coerceIn(0f, 1f)`

### 3.2 계층별 변형 매트릭스 공식

| 카드 계층 | Z-Index | Scale 변형 공식 | Y-Offset 변형 공식 | Rotation 변형 공식 | 불투명도(Alpha) |
| :--- | :---: | :--- | :--- | :--- | :--- |
| **Top Card (Index 0)** | 3 | `1.0f` | `dragOffset.y` | `(dragOffset.x / screenWidth) * 22f` | `1.0f` |
| **Next Card (Index 1)** | 2 | `0.94f + (0.06f * dragProgress)` | `16.dp * (1f - dragProgress)` | `0f` | `0.85f + (0.15f * dragProgress)` |
| **Stack Card (Index 2)**| 1 | `0.88f + (0.06f * dragProgress)` | `32.dp * (1f - dragProgress)` | `0f` | `0.60f + (0.25f * dragProgress)` |

> **디테일 원리**: Top Card를 드래그하여 `dragProgress`가 1.0에 도달하면, Next Card는 정확히 `scale: 1.0f, offset: 0.dp`가 되어 손을 떼는 순간 자연스럽게 다음 카드로 전환됩니다.

---

## 4. 스와이프 방향별 시각적 피드백 & 오버레이

사용자가 카드를 드래그할 때 실시간으로 카드 상단에 투명도와 스케일이 반응하는 **리액티브 오버레이(Reactive Overlay)**가 렌더링됩니다.

```
       [ 📁 상단 스와이프: 폴더 이동 (Blue #0284C7) ]
                            ▲
                            │
  [ 🗑️ 좌측: 삭제 ] ◀────── 덱 ──────▶ [ 💚 우측: 보관 ]
  (Red #EF4444)             │            (Green #10B981)
                            ▼
                [ 아래: 상세 메타데이터 열기 ]
```

### 4.1 방향별 오버레이 세부 명세

#### 1) ◀ 좌측 스와이프: 삭제 대기 (TRASH)
- **트리거 조건**: `dragOffset.x < -20.dp`
- **시각적 테마**: `DeleteAction` (`#EF4444`)
- **피드백 요소**:
  - 카드 우측 상단에 `[ 🗑️ 삭제 ]` 원형 스탬프 뱃지 노출 (각도: -12도 회전)
  - 카드 표면에 붉은색 글래디언트 오버레이 페이드인:  
    `Brush.radialGradient(listOf(Color(0xB3EF4444), Color.Transparent))`
  - 오버레이 Alpha: `(abs(dragOffset.x) / horizontalThreshold).coerceIn(0f, 0.85f)`
- **햅틱**: 임계치 도달 순간 `HapticFeedbackType.SegmentTick` 1회 진동

#### 2) ▶ 우측 스와이프: 보관 유지 (KEEP)
- **트리거 조건**: `dragOffset.x > +20.dp`
- **시각적 테마**: `KeepAction` (`#10B981`)
- **피드백 요소**:
  - 카드 좌측 상단에 `[ 💚 보관 ]` 원형 스탬프 뱃지 노출 (각도: +12도 회전)
  - 카드 표면에 에메랄드 그린 글래디언트 오버레이 페이드인:  
    `Brush.radialGradient(listOf(Color(0xB310B981), Color.Transparent))`
  - 오버레이 Alpha: `(dragOffset.x / horizontalThreshold).coerceIn(0f, 0.85f)`
- **햅틱**: 임계치 도달 순간 `HapticFeedbackType.SegmentTick` 1회 진동

#### 3) ▲ 상단 스와이프: 폴더 지정 이동 (MOVE TO FOLDER)
- **트리거 조건**: `dragOffset.y < -30.dp` 및 `abs(dragOffset.y) > abs(dragOffset.x)`
- **시각적 테마**: `FolderAction` (`#0284C7`)
- **피드백 요소**:
  - 카드 중앙 하단에 `[ 📁 폴더 이동 ]` 캡슐 뱃지 노출
  - 카드 표면에 오션 블루 글래디언트 오버레이 페이드인:  
    `Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0284C7)))`
- **동작**: 상단 임계치(`-120.dp`)를 넘기면 즉시 **[빠른 폴더 선택 바텀시트]** 슬라이드 오픈

---

## 5. 제스처 임계치(Threshold) 및 물리 엔진 로직

### 5.1 판정 기준 (Release Logic)
1. **거리 기준(Distance Threshold)**:
   - 수평: `horizontalThreshold = screenWidth * 0.35f` (화면 폭의 35% 이상 이동 시)
   - 상단 수직: `verticalThreshold = -120.dp` (위로 120dp 이상 드래그 시)
2. **속도 기준(Velocity Fling Threshold)**:
   - 사용자가 빠르게 튕겨 날렸을 때: 수평 속도 `abs(velocityX) >= 1200.dp/s` 이면 이동 거리가 짧아도 즉시 스와이프 확정.
3. **취소 복귀(Snap Back)**:
   - 거리와 속도 모두 미달할 경우 원위치 `(0, 0)`으로 튕기며 복귀 (`Spring.DampingRatioMediumBouncy`).

### 5.2 퇴장 애니메이션 (Fling Out Animation)
- 확정된 방향으로 카드가 가속하며 화면 밖으로 이탈:
  - 목표 위치: `targetX = if (isRight) screenWidth * 1.6f else -screenWidth * 1.6f`
  - 소요 시간: `240ms` (`FastOutSlowInEasing`)
  - 완료 콜백에서 ViewModel에 `SwipeAction.Keep` 또는 `SwipeAction.Delete` 전송.

---

## 6. 1-Tap Undo 플로팅 바 & 상태 복원 애니메이션

사용자가 실수로 사진을 잘못 넘겼을 때의 불안감을 해소하는 즉시 복원 시스템입니다.

### 6.1 플로팅 바 사양 (Floating Pill Spec)
- **위치**: 화면 하단 96dp (하단 액션 버튼 바로 위, 엄지 접근성 최적)
- **형태**: Full Pill Shape (`CircleShape`), 높이 `48.dp`, 배경 `surfaceContainerHighest` (`0xFF334155`), Elevation `12.dp`
- **구성 요소**:
  1. **직전 액션 미니 아이콘**: `🗑️` (빨강) 또는 `💚` (초록)
  2. **상태 레이블**: "사진 1장 삭제됨 (5.2MB)"
  3. **시간 제한 타이머**: 5초 동안 우측으로 줄어드는 미세 프로그레스 라인 (`Height: 2.dp`)
  4. **[실행 취소] 버튼**: `labelLarge`, 컬러 `Primary` (`#818CF8`), 터치 타깃 `48dp`

### 6.2 복원 애니메이션 (Reverse Spring In)
- [실행 취소] 버튼 클릭 시:
  1. 방금 날아갔던 사진이 화면 바깥(예: 좌측 -500dp)에서 원래 중심 `(0, 0)`으로 탄성 있게 역진입 (`Spring.DampingRatioLowBouncy`).
  2. 현재 카드들은 다시 아래로 한 단계씩 내려앉음 (Z-Order 원상 복구).
  3. 세션 카운터가 1 감소 (`33 / 120` -> `32 / 120`).
  4. 햅틱: `HapticFeedbackType.ToggleOn` 경쾌한 2회 틱.

---

## 7. 세션 종료 및 배치 삭제 확인 (Batch Trash Confirmation)

사진 정리를 마치거나 상단 [완료] 버튼을 눌렀을 때, 사용자의 사진을 즉각 영구 삭제하지 않고 **안전 검토 바텀시트**를 거칩니다.

```
+--------------------------------------------------------------+
| 🗑️ 삭제 대기 사진 검토 (Review Trash)                [ 닫기 ] |
| 총 42장의 사진 · 380 MB의 저장공간 확보 예정                  |
+--------------------------------------------------------------+
| [✓ 전체 선택]                              [ 필터: 큰 용량 순 ] |
|                                                              |
|  +-------+  +-------+  +-------+  +-------+                  |
|  | [✓]   |  | [✓]   |  | [ ]   |  | [✓]   |                  |
|  | 8.4MB |  | 5.1MB |  | 3.2MB |  | 12MB  |                  |
|  | (사진)|  | (사진)|  | (제외)|  | (사진)|                  |
|  +-------+  +-------+  +-------+  +-------+                  |
|                                                              |
| ℹ️ 안드로이드 시스템 휴지통으로 안전하게 이동됩니다.         |
|                                                              |
| +----------------------------------------------------------+ |
| |   [🗑️ 41장 휴지통으로 이동 (376.8 MB 즉시 확보)]         | | <- Main CTA
| +----------------------------------------------------------+ |
+--------------------------------------------------------------+
```

### 7.1 Scoped Storage OS 권한 다이얼로그 연계 UX
1. 사용자가 `[휴지통으로 이동]` 버튼을 탭하면,
2. PocketShrink는 Android OS 표준 `MediaStore.createTrashRequest` 다이얼로그를 트리거합니다.
3. 시스템 다이얼로그 발생 직전 100ms 간 인앱 토스트:  
   *"안드로이드 시스템 보안을 위해 사진 삭제 권한을 허용해 주세요."*
4. 사용자가 OS 다이얼로그에서 [허용(Allow)]을 누르면,
   - 확보된 용량 축하 파티클(Lottie) 애니메이션 재생.
   - 대시보드로 돌아가며 실시간 용량 절감 카운터 갱신.

---

## 8. Jetpack Compose 구현 코드 스펙 (`SwipeDeck.kt`)

```kotlin
@Composable
fun SwipeableDeck(
    photos: List<PhotoItem>,
    onSwipeLeft: (PhotoItem) -> Unit,   // Delete
    onSwipeRight: (PhotoItem) -> Unit,  // Keep
    onSwipeUp: (PhotoItem) -> Unit,     // Move
    modifier: Modifier = Modifier
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val thresholdPx = with(LocalDensity.current) { (screenWidth * 0.35f).toPx() }
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // 최대 3장의 카드만 렌더링 (역순: Index 2 -> Index 0)
        photos.take(3).reversed().forEachIndexed { reverseIndex, photo ->
            val index = photos.take(3).size - 1 - reverseIndex
            val isTopCard = index == 0

            val offsetX = remember { Animatable(0f) }
            val offsetY = remember { Animatable(0f) }

            // 하위 카드 변형 보간 계산
            val progress = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)
            val scale = if (isTopCard) 1.0f else (0.94f - (index - 1) * 0.06f) + (0.06f * progress)
            val translateY = if (isTopCard) offsetY.value else ((index * 16).dp.value * (1f - progress))

            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isTopCard) 6.dp else 2.dp),
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(0.72f)
                    .graphicsLayer {
                        translationX = if (isTopCard) offsetX.value else 0f
                        this.translationY = translateY
                        scaleX = scale
                        scaleY = scale
                        rotationZ = if (isTopCard) (offsetX.value / thresholdPx) * 15f else 0f
                    }
                    .then(
                        if (isTopCard) {
                            Modifier.pointerInput(photo.id) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        coroutineScope.launch {
                                            offsetX.snapTo(offsetX.value + dragAmount.x)
                                            offsetY.snapTo(offsetY.value + dragAmount.y)
                                        }
                                    },
                                    onDragEnd = {
                                        coroutineScope.launch {
                                            when {
                                                offsetX.value > thresholdPx -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                                    offsetX.animateTo(thresholdPx * 3f, tween(240))
                                                    onSwipeRight(photo)
                                                }
                                                offsetX.value < -thresholdPx -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                    offsetX.animateTo(-thresholdPx * 3f, tween(240))
                                                    onSwipeLeft(photo)
                                                }
                                                offsetY.value < -120.dp.toPx() -> {
                                                    offsetY.animateTo(-thresholdPx * 3f, tween(240))
                                                    onSwipeUp(photo)
                                                }
                                                else -> {
                                                    // Snap back
                                                    launch { offsetX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                                                    launch { offsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        } else Modifier
                    )
            ) {
                PhotoCardContent(photo = photo, offsetX = offsetX.value, thresholdPx = thresholdPx)
            }
        }
    }
}
```
