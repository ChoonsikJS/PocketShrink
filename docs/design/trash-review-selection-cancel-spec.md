# 🎨 UI/UX & Architecture Specification: 삭제 대기 검토 내 선택 취소 및 보관 복원

- **문서 버전**: v1.0
- **작성일**: 2026-10-01
- **담당 에이전트**: `ui_ux_designer` & `android_core_dev`
- **상위 에픽**: EPIC 2 (Fluid Gesture Cleanup & Folder Management)
- **관련 클래스**: `BatchTrashReviewBottomSheet.kt`, `SwipeViewModel.kt`, `SwipeContract.kt`, `PhotoRepository.kt`

---

## 1. 📐 화면 레이아웃 및 컴포넌트 와이어프레임

```
┌────────────────────────────────────────────────────────┐
│  🗑️ 삭제 대기 사진 검토                             [✕] │
│  총 5장 중 3장 선택됨 · 12.4 MB 확보 예정                │
│                                                        │
│  [선택 해제] ──▶ (전체 선택 시 [선택 해제], 해제 시 [전체 선택])│
├────────────────────────────────────────────────────────┤
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ [✓] 2.1 MB   │  │ [✓] 4.5 MB   │  │ [  ] 5.8 MB  │  │
│  │              │  │              │  │  (딤 처리)    │  │
│  │              │  │              │  │  [보관 유지]  │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
│  ┌──────────────┐  ┌──────────────┐                    │
│  │ [✓] 5.8 MB   │  │ [  ] 3.2 MB  │                    │
│  │              │  │  (딤 처리)    │                    │
│  │              │  │  [보관 유지]  │                    │
│  └──────────────┘  └──────────────┘                    │
├────────────────────────────────────────────────────────┤
│  ℹ️ 선택 해제된 사진은 삭제되지 않고 안전하게 보관됩니다.   │
├────────────────────────────────────────────────────────┤
│  ┌───────────────────────┐  ┌────────────────────────┐ │
│  │ ↩️ 2장 삭제 취소(보관)  │  │ 🗑️ 3장 완전 삭제       │ │
│  │ (SurfaceVariant/Violet)│  │ (VividCoral)           │ │
│  └───────────────────────┘  └────────────────────────┘ │
└────────────────────────────────────────────────────────┘
```

---

## 2. 🧩 UI 컴포넌트 상세 명세 (Component Details)

### 2.1 헤더 영역 (Header & Quick Toggle)
- **Title**: `🗑️ 삭제 대기 사진 검토` (`titleLarge`, `FontWeight.Bold`)
- **Subtitle**: 
  - `selectedCount > 0`: `총 ${totalCount}장 중 ${selectedCount}장 선택됨 · ${selectedSizeBytes} 확보 예정`
  - `selectedCount == 0`: `총 ${totalCount}장 · 삭제할 사진이 선택되지 않음`
- **Toggle Button**:
  ```kotlin
  TextButton(
      onClick = {
          if (allSelected) {
              selectedPhotoIds.clear()
          } else {
              selectedPhotoIds.clear()
              selectedPhotoIds.addAll(distinctTrashed.map { it.id })
          }
          haptic.performHapticFeedback(HapticFeedbackType.Light)
      }
  ) {
      Text(
          text = if (allSelected) "선택 해제" else "전체 선택",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold
      )
  }
  ```

### 2.2 썸네일 그리드 아이템 상태 (Grid Item States)
- **Active Selection (삭제 대상)**:
  - 테두리: `BorderStroke(2.dp, VividCoral)`
  - 오버레이 아이콘: 원형 배경(`VividCoral`) + 체크 아이콘(`Icons.Default.Check`, Color.White)
  - 투명도: `Modifier.alpha(1.0f)`
- **Deselected (선택 취소 / 보관 유지 대상)**:
  - 테두리: `BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))`
  - 오버레이 아이콘: 반투명 검은 원형 배경 + 비어있는 링 테두리
  - 투명도: `Modifier.alpha(0.45f)`
  - 뱃지: 카드 하단 중앙에 초록빛 `[보관]` 뱃지 오버레이 (`Container: EmeraldGreen.copy(0.2f)`, `Text: EmeraldGreen`)

### 2.3 하단 액션 버튼 영역 (Smart Action Footer)
상태에 따라 가변 레이아웃 제공:

1. **일부 선택 상태 (`0 < selectedCount < totalCount`)**:
   - 수평 2분할 버튼 행 (`Row`, `horizontalArrangement = Arrangement.spacedBy(8.dp)`):
     - **보조 버튼 (취소/보관)**: `Weight(1f)`, 배경 `SurfaceVariant`, 텍스트 `↩️ ${unselectedCount}장 삭제 취소`
     - **주 버튼 (삭제)**: `Weight(1.4f)`, 배경 `VividCoral`, 텍스트 `🗑️ ${selectedCount}장 완전 삭제`
2. **전체 선택 상태 (`selectedCount == totalCount`)**:
   - 단일 버튼: `Modifier.fillMaxWidth()`, 배경 `VividCoral`, 텍스트 `🗑️ ${totalCount}장 완전 삭제 (${totalTrashedSize} 확보)`
3. **전체 해제 상태 (`selectedCount == 0`)**:
   - 단일 버튼: `Modifier.fillMaxWidth()`, 배경 `ElectricViolet`, 텍스트 `↩️ 전체 삭제 취소 (모두 보관하기)`

---

## 3. 🔄 아키텍처 및 데이터 흐름 (Data Flow & State Machine)

```mermaid
sequenceDiagram
    autonumber
    actor User as 사용자
    participant Sheet as BatchTrashReviewBottomSheet
    participant VM as SwipeViewModel
    participant Repo as PhotoRepository
    participant DB as Room DB (photoDao)
    participant MS as MediaStore / OS

    User->>Sheet: 특정 사진 탭 (체크 해제: 선택 취소)
    Sheet->>Sheet: selectedPhotoIds.remove(photoId)
    Sheet->>Sheet: UI 딤(Dim) 처리 및 [보관] 뱃지 전환

    alt 시나리오 1: [M장 삭제 취소(보관)] 클릭
        User->>Sheet: [M장 삭제 취소] 클릭
        Sheet->>VM: onEvent(SwipeUiEvent.CancelTrashForPhotos(unselectedIds))
        VM->>Repo: restoreFromTrash(unselectedIds)
        Repo->>DB: updateTrashPendingStatus(unselectedIds, isPending = false)
        Repo->>DB: updateKeptStatus(unselectedIds, isKept = true)
        VM->>Sheet: trashedPhotos 목록에서 제외
        VM-->>User: "M장의 사진이 보관 목록으로 복원되었습니다" Toast
    else 시나리오 2: [N장 완전 삭제] 클릭 (잔여 M장 자동 보관)
        User->>Sheet: [N장 완전 삭제] 클릭
        Sheet->>Sheet: 확인 다이얼로그 표시 (선택 N장 삭제, 미선택 M장 보관 안내)
        User->>Sheet: 다이얼로그 확정
        Sheet->>VM: onEvent(SwipeUiEvent.ConfirmBatchDelete(selectedIds, unselectedIds))
        VM->>Repo: restoreFromTrash(unselectedIds) (미선택 안전 복원)
        VM->>MS: createDeleteRequest(selectedUris) (선택된 것만 삭제 요청)
        MS-->>User: OS 삭제 확인 시스템 팝업 노출
    end
```

---

## 4. 🛠️ 구현 대상 인터페이스 및 모델 정의 (Draft Code)

### 4.1 `SwipeContract.kt` 이벤트 확장
```kotlin
sealed interface SwipeUiEvent : UiEvent {
    // ... 기존 이벤트 유지 ...
    
    // 신규 추가
    data class CancelTrashForPhotos(val photoIds: List<Long>) : SwipeUiEvent
    data object DeselectAllTrash : SwipeUiEvent
    data object SelectAllTrash : SwipeUiEvent
    data class ConfirmBatchDeleteWithRestoration(
        val selectedPhotoIds: List<Long>,
        val unselectedPhotoIds: List<Long>
    ) : SwipeUiEvent
}
```

### 4.2 `PhotoDao.kt` 쿼리 확장
```kotlin
@Query("UPDATE photos SET is_trash_pending = 0, is_kept = 1 WHERE media_store_id IN (:ids)")
suspend fun restorePhotosFromTrash(ids: List<Long>)
```

### 4.3 `PhotoRepository.kt` 도메인 계약
```kotlin
suspend fun restoreFromTrash(photoIds: List<Long>): AppResult<Unit>
```
