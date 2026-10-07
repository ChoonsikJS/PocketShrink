# 📝 [2026-10-07] 회의록: 앨범 실시간 사진 수 동기화, 압축 백그라운드 UX 개선, 폴더 전수 압축 시 정리 다이얼로그

- **일시**: 2026-10-07 16:50 (KST)
- **참석자**: 사용자(PO), `scrum_secretary`, `ui_ux_designer`, `android_core_dev`, `android_ui_dev`
- **회의 목적**: 실기기 테스트 피드백 3대 요구사항 분석 및 해결 방안 정의
  1. 앨범/기타 폴더 내 사진 개수가 폴더 진입 시에만 갱신되는 현상
  2. 압축 진행 중 전체화면 로딩만 쳐다보고 있어야 하는 답답함 해소
  3. 폴더 내 모든 파일 압축 시 해당 빈 폴더 삭제 및 생성된 ZIP의 팟샤 폴더 이동 확인

---

## 1. 주요 논의 안건 및 원인 분석 (Agenda & Root Cause)

### 안건 1. 앨범 목록에서 사진 수가 폴더에 진입해야만 갱신되는 현상
- **원인 분석**:
  - `folders` 테이블의 `photo_count` 컬럼이 정적으로 저장되어 있음.
  - 사용자가 스와이프 정리(삭제/보관)를 하거나 사진을 이동/삭제해도 `folders` 테이블의 `photo_count`는 갱신되지 않음.
  - 사용자가 특정 폴더에 진입하면 `FolderDetailViewModel`이 `syncFolderPhotos()`를 호출하여 그제서야 해당 폴더의 `photo_count`를 갱신하기 때문에, 앨범 목록 화면에서는 폴더 진입 전까지 과거 수치가 표시됨.
- **해결 방안 (`android_core_dev`)**:
  - `PhotoRepository.getAllFolders()` 쿼리에서 `folders` 테이블과 활성 사진(`photos` 테이블 중 `is_trash_pending = 0 AND is_archived = 0`)을 LEFT JOIN하여 `COUNT(p.media_store_id)`를 실시간 집계.
  - 사진의 삭제/보관/이동/복원 시 Room Flow를 통해 앨범 목록의 사진 개수 및 커버 사진이 폴더 진입 없이도 0ms 즉시 자동 갱신되도록 개선.

### 안건 2. 압축 중 로딩만 보고 있어야 하는 불편함
- **원인 분석**:
  - 기존에는 `FolderDetailScreen` 등에서 압축 시 화면 전체가 `CircularProgressIndicator` 하나로 덮여 UI가 완전히 차단됨.
  - 진행률(%), 처리 중인 파일 수, 파일명이 표시되지 않아 멍하니 기다려야 함.
- **해결 방안 (`ui_ux_designer` + `android_ui_dev`)**:
  - 사용자가 선택한 추천 UX: **실시간 진행률 팝업 다이얼로그 + '백그라운드로 전환' 버튼**.
  - `archiveRepository.compressFolderPhotos`의 `onProgress(percentage, currentFile)` 콜백 활성화.
  - 팝업 다이얼로그: "ZIP 압축 진행 중 (15/50장, 30%)", 현재 파일명, 부드러운 게이지 바 표시.
  - `[백그라운드로 전환]` 클릭 시: 다이얼로그가 닫히고 하단에 미니 플로팅 캡슐 바로 최소화되어, 사용자는 앨범/스와이프/설정 등 앱의 다른 화면을 자유롭게 계속 이용 가능.
  - 압축 완료 시: "ZIP 압축 완료 (NN MB 절감)" 스낵바 및 토스트 알림 제공.

### 안건 3. 폴더 내 모든 파일 압축 시 원본 폴더 삭제 및 팟샤 폴더 이동 다이얼로그
- **요구사항**:
  - 폴더 내 모든 사진을 압축하고 원본 삭제(`deleteOriginal == true`)를 선택한 경우, 원본 디렉토리는 텅 빈 상태가 됨.
  - 갤러리에 빈 폴더가 남아있는 지저분함을 방지하기 위해 사용자에게 확인 다이얼로그 표출:
    - **다이얼로그**: "폴더 내 모든 사진이 압축되었습니다. 빈 원본 폴더를 정리(삭제)하고 생성된 ZIP 파일을 팟샤 전용 보관함('PocketShrink/Archives')으로 이동할까요?"
    - **옵션 1 (추천)**: `[팟샤 보관함으로 이동 & 폴더 삭제]` → ZIP을 `/sdcard/PocketShrink/Archives/`로 이동, 원본 빈 폴더 삭제 및 Room DB 갱신.
    - **옵션 2**: `[현재 폴더에 유지]` → 기존처럼 원본 폴더 위치에 ZIP 유지.

---

## 2. 핵심 결정 사항 (Key Decisions)

1. **[결정 1 - Core DB]**: `getAllFoldersFlow()`를 `photos` 실시간 카운트 집계 쿼리로 전면 개편하여 폴더 진입 전 사진 수 불일치 원천 해소.
2. **[결정 2 - UI/UX]**: 전역 `ArchiveProgressManager`를 도입하여 압축 진행 상태를 ViewModel 및 Compose 계층에서 관찰 가능하게 만들고, 실시간 진행 팝업 + 백그라운드 전환(하단 미니 캡슐 바) 구현.
3. **[결정 3 - Feature/Storage]**: 폴더 전수 압축 및 원본 삭제 시 후속 처리 다이얼로그를 표시하고, 사용자 동의 시 ZIP을 팟샤 전용 폴더로 이동 후 원본 디렉토리 완전 정리.

---

## 3. 액션 아이템 (Action Items)

| 우선순위 | 담당자 | 작업 내용 | 목표 기한 | 상태 |
| :--- | :--- | :--- | :--- | :--- |
| **P0** | `android_core_dev` | `FolderDao` & `PhotoRepositoryImpl`: `getAllFoldersFlow` 실시간 사진 수 집계 쿼리 구현 | 2026-10-07 | 진행 예정 |
| **P0** | `android_core_dev` | `ArchiveProgressManager` 구축 및 `ArchiveRepositoryImpl` 실시간 진행률 브로드캐스팅 연동 | 2026-10-07 | 진행 예정 |
| **P0** | `android_ui_dev` | 실시간 압축 진행 팝업 다이얼로그 및 백그라운드 미니 플로팅 캡슐 바 UI 구현 | 2026-10-07 | 진행 예정 |
| **P0** | `android_core_dev` + `android_ui_dev` | 폴더 전수 압축 시 팟샤 폴더 이동 및 빈 폴더 삭제 확인 다이얼로그 & 파이프라인 연동 | 2026-10-07 | 진행 예정 |
| **P0** | `scrum_secretary` | 기획 명세서(`specs/`) 및 구현 계획서(`plans/`) 작성 및 백로그 갱신 | 2026-10-07 | 완료 |
