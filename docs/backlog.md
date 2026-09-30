# 📋 Sprint & Project Backlog: PocketShrink (SideSnap)

본 문서는 **안드로이드 사진 정리/압축/폴더링 앱**의 요구사항, 사용자 스토리, 세부 태스크 및 진행 상태를 종합적으로 추적하는 프로젝트 백로그입니다.

---

## 📌 스프린트 상태 요약 (Sprint Status)

- **스프린트 명칭**: **Sprint 1.5 (전체 정리 리워크, 핀치 줌 & 아카이브 병합 무결성)**
- **스프린트 기간**: 2026-10-01 (완료)
- **스프린트 1.5 달성률**: **100% (P0 9/9 태스크 구현 및 검증 완료)**
- **스프린트 성과 요약**:
  1. **전체 정리 메인 허브 4탭 체계**: 상단 "정리하기", [최근 사진 / 월별 사진 / 앨범 / 기타 폴더] 서브탭 분할 및 테마별 쾌속 스와이프 진입 프로토타입 구현 (`CleanupHubScreen`).
  2. **하단 탭 메뉴 개편**: `[정리하기]`, `[앨범]`, `[스크린샷 정리]` 3대 메뉴 체계 확립.
  3. **풀스크린 핀치 줌 뷰어**: 스와이프 카드 탭 시 확대 뷰어 호출 및 핀치 제스처/더블 탭(최대 4.0x) 지원 (`FullScreenPhotoViewerDialog`).
  4. **앨범 상세 롱 터치 선택 모드**: 사진 목록 길게 누름 시 즉시 선택 모드 및 자동 체크 전환 (`FolderDetailScreen`).
  5. 🌟 **아카이브 무손실 트랜잭션 병합**: 동일 폴더 내 아카이브 공존 시 "기존 아카이브 병합" vs "새 아카이브 분기(`(2).zip`)" 분기 처리 및 2+2 압축 시 4장 무결성 보존 실증.

---

## 📊 진척률 대시보드 (Progress Metrics)

```
- [Sprint 1 MVP (P0 & P1)]: [========================================] 100% (23/23 Done)
- [Total Project (with P2)]: [===================================-----]  89% (23/26 Done)

• 🎨 UI/UX Design  : 5 / 5 Done (100%)  [P2: DES-106 이관]
• ⚙️ Core / Arch    : 6 / 6 Done (100%)  [P2: CORE-107 이관]
• 📱 UI / Compose   : 6 / 6 Done (100%)  [P2: UI-107 이관]
• 📝 Scrum / Doc    : 6 / 6 Done (100%)  [모든 ADR 및 회의록, Superpowers 인프라 완결]
```

---

## 🎯 에픽(Epic)별 달성 현황

| Epic ID | 에픽 명칭 | 상태 | 핵심 산출물 및 구현 클래스 |
| :--- | :--- | :---: | :--- |
| **EPIC 1** | **Media Scanner & Storage Engine** | **100% 달성** | `MediaStoreScanner`, `PhotoRepositoryImpl`, `AppDatabase` |
| **EPIC 2** | **Fluid Gesture Cleanup & Folder Management** | **100% 달성** | `SwipeCleanupScreen`, `SwipeViewModel`, `FolderOrganizerScreen` |
| **EPIC 3** | **In-Folder ZIP Compression & Archive (Killer)** | **100% 달성** | `ZipArchiveEngine`, `ArchiveRepositoryImpl`, `ZipViewerScreen` |
| **EPIC 4** | **Storage Impact Dashboard & Analytics** | **기반 완료** | `ArchiveEntity.savedBytes`, `PocketShrinkNavHost` 연동 |

---

## 🚀 세부 태스크 보드 (Detailed Task Board)

### 1. Done (구현 및 검증 완료) ✅ (총 20건)

#### [기획 / 아키텍처 문서화] (`scrum_secretary`)
- [x] **`SETUP-001`** 안드로이드 4인 멀티 에이전트 시스템 역할 정의 (`AGENTS.md`)
- [x] **`SETUP-002`** 프로젝트 디렉토리 및 문서 저장소 구조 수립 (`docs/`)
- [x] **`SETUP-003`** 프로젝트 킥오프 회의 진행 및 회의록 아카이빙 (`docs/meetings/2026-09-29-kickoff.md`)
- [x] **`SETUP-004`** ⚡ **[Superpowers]** Antigravity Superpowers 프레임워크 23개 스킬셋 구축 및 4인 에이전트 결합 (`.agent/`, `AGENTS.md`, `ADR-0003`)
- [x] **`REQ-001`** 신규 요구사항(정리/압축/폴더링) 분석 및 회의록 작성 (`docs/meetings/2026-09-29-photo-cleanup-requirements.md`)
- [x] **`DOC-101`** 요구사항 분석 및 스프린트 백로그 상세 분해 (`docs/backlog.md`)
- [x] **`DOC-102`** [ADR-001] Zip4j 인폴더 압축 및 Scoped Storage 원자적 트랜잭션 기록 (`docs/adr/0001-in-folder-zip-compression-and-storage.md`)
- [x] **`DOC-103`** [ADR-002] MVI 아키텍처 및 StateFlow/SharedFlow 표준 채택 기록 (`docs/adr/0002-mvi-state-management.md`)
- [x] **`DOC-104`** 스프린트 1 구현 완료 검토 및 스프린트 리뷰 회의록 작성 (`docs/meetings/2026-09-29-sprint1-review.md`)
- [x] **`DOC-105`** [ADR-003] Superpowers 프레임워크 도입 및 4인 멀티 에이전트 통합 기록 (`docs/adr/0003-antigravity-superpowers-integration.md`)

#### [UI/UX 디자인] (`ui_ux_designer`)
- [x] **`DES-101`** M3 디자인 시스템 토큰(Theme Tokens, 모던 딥 다크/클린 라이트 팔레트, 햅틱/모션 가이드) (`docs/design/theme-tokens.md`)
- [x] **`DES-102`** 틴더식 스와이프 제스처 카드 스택 인터랙션 명세 (좌/우/상 오버레이 및 1-Tap Undo) (`docs/design/swipe-cleanup-spec.md`)
- [x] **`DES-103`** 🌟 [킬러 기능] 인폴더 압축(Zip Archive) 다이얼로그 및 실시간 진행 프로그레스 UI 명세 (`docs/design/zip-archive-spec.md`)
- [x] **`DES-104`** 아카이브(ZIP) 내부 사진 그리드 뷰어 및 1-Tap 선택 복원 UX 흐름 명세 (`docs/design/zip-archive-spec.md`)
- [x] **`DES-105`** 스마트 폴더 브라우저 및 드래그 앤 드롭 카테고리화 화면 설계 (`docs/design/folder-organizer-spec.md`)

#### [코어 / 아키텍처 개발] (`android_core_dev`)
- [x] **`CORE-101`** Android 13+ 세분화 권한 및 MediaStore Scoped Storage 비동기 스캐너 (`MediaStoreScanner.kt`)
- [x] **`CORE-102`** Clean Architecture 레이어 분리, Hilt DI 모듈(`DatabaseModule`, `EngineModule`, `RepositoryModule`) 구축
- [x] **`CORE-103`** 🌟 [킬러 기능] `ZipArchiveEngine` (Zip4j 기반 인폴더 원자적 압축, CRC32 체크섬 무결성 검증, 임시파일 안전 교체)
- [x] **`CORE-104`** WorkManager 및 비동기 Flow 파이프라인 기반 압축/해제 프로그레스 스트림 연동
- [x] **`CORE-105`** Room DB 스키마(`PhotoEntity`, `FolderEntity`, `ArchiveEntity`, `ArchiveItemEntity`) 및 DAOs 구현
- [x] **`CORE-106`** ZIP 내부 엔트리 스트리밍 InputStream 리더 (전체 압축 해제 없는 고속 썸네일 디코딩 엔진)
- [x] **`FIX-001`** Google Pixel 7 Pro 즉시 종료(Crash) 원인 분석 및 해결 (`INTERNET` 권한 추가, `getRecentActivePhotos` 실기기 연동, AVD Host GPU 가속 최적화)

#### [UI / 피처 / 컴포즈 개발] (`android_ui_dev`)
- [x] **`UI-101`** Jetpack Compose Material 3 기반 테마(`Theme.kt`, `Color.kt`, `Type.kt`, `Shapes.kt`) 구현
- [x] **`UI-102`** Tinder 스타일 60fps 물리 모션 스와이프 카드 덱(`SwipeCleanupScreen.kt`, `SwipeCardDeck`) 구현
- [x] **`UI-103`** 스와이프 1-Tap Undo 플로팅 바 및 빠른 폴더 지정 바텀시트 구현
- [x] **`UI-104`** 🌟 [킬러 기능] 인폴더 압축 실행 바텀시트(`ZipArchiveBottomSheet`) 및 실시간 애니메이션 게이지 구현
- [x] **`UI-105`** 스마트 앨범 그리드 화면(`FolderOrganizerScreen.kt`) 및 사진 다중 선택(Multi-select) 모드 구현
- [x] **`UI-106`** ZIP 아카이브 내부 사진 뷰어 화면(`ZipViewerScreen.kt`) 및 1-Tap 선택 복원(Selective Restore) UI 구현

#### [사용자 피드백 반영 및 UX 고도화 (Sprint 1.1 & 1.2)] (`all_team`)
- [x] **`IMP-001`** 메인 스와이프 덱에서 새 폴더 생성 및 즉시 이동 다이얼로그 연동 (`QuickFolderAssignSheet.kt`, `FolderDao.kt`)
- [x] **`IMP-002`** 메인 화면을 '사진 전체 정리'로 설정하고 하단 탭에 '스크린샷 정리' 별도 메뉴 신설 (`PocketShrinkNavHost.kt`)
- [x] **`IMP-003`** 둘러보기 및 스마트 앨범을 '정리함'으로 통합 명칭 변경 및 박스 아이콘(`Icons.Filled.Inventory2`) 교체
- [x] **`IMP-004`** 정리함 폴더 클릭 시 폴더 상세 열람 화면(`FolderDetailScreen.kt`) 및 다중선택/선택압축 연동
- [x] **`IMP-005`** ZIP 아카이브 UI를 게이지 바(`ZipArchiveBar.kt`)로 전면 개편 및 📦 이외 이모지 완전 정제
- [x] **`IMP-006`** MediaStore `DATE_ADDED` 폴백 및 한글 "스크린샷" 검출 보강, 권한 승인 시점 실시간 동기화
- [x] **`IMP-007`** 스와이프 정리 화면 상단 뒤로가기 버튼을 실시간 새로고침(`Refresh`) 버튼으로 교체
- [x] **`IMP-008`** 🌟 [압축 엔진 안정화] Android 11+ Scoped Storage 디렉토리 쓰기 폴백 및 스마트 JPEG 경량화(80% 퀄리티 재인코딩) 압축 엔진 완전 가동 (`ZipArchiveEngine.kt`, `ArchiveRepositoryImpl.kt`)
- [x] **`IMP-009`** 🌟 [압축 사진 열람] ZIP 무압축 실시간 비트맵 스트리밍 썸네일 디코딩 및 고화질 확대 프리뷰 모달 UI 구현 (`ZipViewerScreen.kt`, `ZipViewerViewModel.kt`)
- [x] **`IMP-010`** 폴더 상세 화면 상단 액션을 '선택'/'취소'/'전체선택'으로 개편하고 하단 플로팅 듀얼 액션 바([🗑️ 삭제] / [📦 압축]) 및 안전 삭제 다이얼로그 추가 (`FolderDetailScreen.kt`)
- [x] **`IMP-011`** 압축 설정 바텀시트 레이아웃 개편 (파일명 -> 프리셋 선택 -> 안전휴지통 이동), 독립 시뮬레이터 제거 및 하단 버튼에 예상 절감량 결합 (`ZipArchiveBottomSheet.kt`)
- [x] **`IMP-012`** 정리함 탭 거대 검색창 제거 및 상단 TopAppBar 인라인 확장형 검색창(`OutlinedTextField`)으로 재설계 (`FolderOrganizerScreen.kt`)
- [x] **`IMP-013`** 하단 세 번째 탭 명칭을 '스크린샷'에서 '스크린샷 정리'로 변경 (`PocketShrinkNavHost.kt`)
- [x] **`IMP-014`** 탭 전환 시 스와이프 정리 세션 진행 상태 초기화 방지 및 덱 보존 (`SwipeViewModel.kt`)
- [x] **`IMP-015`** 정리함 실시간 검색 기능 구현 (폴더 및 ZIP 아카이브 동시 필터링 및 검색 결과 안내) (`FolderOrganizerScreen.kt`)
- [x] **`IMP-016`** 정리함 태그 기능 완전 정제 (카테고리 칩 바 및 다이얼로그 태그 선택 제거) (`FolderOrganizerScreen.kt`)
- [x] **`IMP-017`** 위로 스와이프 시 '폴더 이동' 오버레이 위치를 카드 중앙으로 재배치하여 드래그 중 시인성 대폭 개선 (`SwipeCardDeck.kt`)
- [x] **`IMP-018`** 🌟 [압축 기본 경로] 압축 시 기본 저장 경로를 기존 사진이 위치한 폴더로 자동 지정 (`FolderDetailScreen.kt`, `ArchiveRepositoryImpl.kt`)
- [x] **`IMP-019`** 🌟 [실제 ZIP 파일 생성] Scoped Storage 쓰기 정상화, 원자적 파일 이동 및 `MediaScannerConnection` 연동을 통한 실물 압축 파일 디스크 생성 보장 (`ZipArchiveEngine.kt`, `ArchiveRepositoryImpl.kt`)
- [x] **`IMP-020`** 🌟 [실제 파일 삭제] 휴지통 확정 시 Room DB뿐 아니라 디스크 실물 파일(`File.delete()`) 및 `ContentResolver` MediaStore 레코드 동시 영구 삭제 (`PhotoRepositoryImpl.kt`, `PhotoDao.kt`)
- [x] **`IMP-021`** 🛡️ [연속 탭 크래시 방지] 고속 연속 삭제 시 중복 ID 삽입 방지(dedup), 전체 사진 수 한도(`coerceAtMost`) 보정 및 Grid key 중복 크래시 원천 차단 (`SwipeViewModel.kt`, `BatchTrashReviewBottomSheet`)
- [x] **`IMP-022`** 💚 [보관 Undo 활성화] 보관(Keep) 선택 시 `timestamp` 키 기반 5초 타이머 강제 리셋 및 원형 실행 취소 버튼 시각적 피드백(보라색 테두리/컨테이너) 강화 (`UndoPillBar.kt`, `SwipeCleanupScreen.kt`, `SwipeContract.kt`)
- [x] **`IMP-023`** 🗂️ [아카이브 스택 뷰] 정리함 탭 아카이브를 스택형 배너(`StackedArchiveBanner`)로 축약하고 탭 시 전용 아카이브 목록 바텀시트(`ArchiveListBottomSheet`) 표시 (`FolderOrganizerScreen.kt`)
- [x] **`CORE-201`** 📁 **[물리 폴더 생성]** `/sdcard/Pictures/` 경로에 실제 `File.mkdirs()` 실행 및 빈 폴더도 Room DB 보존 (`PhotoRepositoryImpl.kt`, `FolderDao.kt`)
- [x] **`CORE-202`** 🚚 **[물리 파일 이동 파이프라인]** 스와이프/상세화면 사진 이동 시 실제 파일 `renameTo()`/`copyTo()`, `MediaScannerConnection` 재등록, Room DB 동기화 (`PhotoRepositoryImpl.kt`, `FolderDetailViewModel.kt`)
- [x] **`CORE-203`** 📦 **[인폴더 ZIP 실제 압축]** 대상 사진 위치 폴더 내 직접 ZIP 파일 생성, 38.6%+ 용량 압축 및 무결성 보장 (`ZipArchiveEngine.kt`, `ArchiveRepositoryImpl.kt`)
- [x] **`CORE-204`** ⚡ **[실시간 파일 감지 및 동기화]** Scoped Storage 및 MediaStore 색인 파이프라인을 통한 즉각적인 UI 반영 (`MediaStoreScanner.kt`, `PhotoRepositoryImpl.kt`)
- [x] **`UI-201`** 📐 **[정리함 그리드 3열 개편]** `FolderOrganizerScreen`의 그리드를 `GridCells.Fixed(3)`으로 개편하고 3열에 최적화된 모던 카드 레이아웃 적용 (`FolderOrganizerScreen.kt`)
- [x] **`UI-202`** 🧹 **[더미/샘플 데이터 완전 제거]** `sampleFolders()` 및 임시 태그/카테고리 제거, 실기기 실제 데이터만 100% 바인딩 (`FolderOrganizerScreen.kt`, `QuickFolderAssignSheet.kt`, `ZipViewerScreen.kt`)

---

### 2. Sprint 1.3: Urgent Enhancements & Advanced Folder Management (Completed) ✅ (총 7건)

사장님의 긴급 지시사항(Unzip 엔트리 삭제, 새로고침 영속화, 기본 뷰어 모드, 롱터치 컨텍스트 메뉴, 폴더 전용 스와이프)에 따른 최우선(P0) 스프린트 태스크 목록 및 전수 검증 완료 현황입니다:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-301`** | **P0** | Core/Engine | `android_core_dev` | **Unzip 시 Zip 엔트리 실물 삭제 및 아카이브 갱신/소멸**: `zipFile.removeFile()`, 0개 시 zip 파일 소각, DB 동기화 (`ZipArchiveEngineImpl.kt`, `ArchiveRepositoryImpl.kt`) | **Done** |
| **`CORE-302`** | **P0** | Core/DB | `android_core_dev` | **보관(Keep) 상태 영속화 및 수동 새로고침 시 덮어쓰기 방지**: `is_kept` 플래그, Upsert 시 상태 보존, `getRecentActivePhotos` 필터링 (`PhotoEntity.kt`, `PhotoDao.kt`, `PhotoRepositoryImpl.kt`) | **Done** |
| **`CORE-303`** | **P0** | Core/Folder | `android_core_dev` | **폴더 삭제 및 2-Way 폴더 이동 파이프라인**: 폴더 물리 삭제, 폴더 째로 이동, 사진 전체 이동 후 기존 폴더 삭제 (`PhotoRepositoryImpl.kt`, `FolderDao.kt`) | **Done** |
| **`UI-301`** | **P0** | UI/Viewer | `android_ui_dev` | **폴더 상세 및 ZIP 뷰어 풀스크린 포토 뷰어(기본 뷰어) 구현**: 일반 탭 시 전체 화면 갤러리 뷰어 오픈, 선택 모드 시에만 체크박스 토글 (`FullScreenPhotoViewerDialog.kt`, `FolderDetailScreen.kt`, `ZipViewerScreen.kt`) | **Done** |
| **`UI-302`** | **P0** | UI/Organizer | `android_ui_dev` | **정리함 폴더 길게 누르기(Long Click) 및 컨텍스트 바텀시트 구현**: 스와이프, 삭제, 압축, 상세정보, 이동 5개 메뉴 및 2-Way 이동 다이얼로그 (`FolderOrganizerScreen.kt`, `FolderContextMenuBottomSheet.kt`) | **Done** |
| **`UI-303`** | **P0** | UI/Swipe | `android_ui_dev` | **폴더 전용 스와이프 정리 화면 연동**: `Screen.FolderSwipeCleanup` 네비게이션 라우트, 특정 폴더 사진만 로드 및 타이틀 `"{folderName} 정리"` 바인딩 (`PocketShrinkNavHost.kt`, `SwipeViewModel.kt`) | **Done** |
| **`REV-301`** | **P0** | QA/Review | `code-reviewer` | **에뮬레이터 실기기 터치 & adb 디스크 파일 5대 항목 전수 검증**: `unzip -l`, 새로고침 덱 보존, 롱터치 바텀시트 캡처 증빙 (`AGENTS.md`) | **Done** |

---

### 3. Sprint 1.4: Temporary Clipboard Copy for Archived Photos 📋 (총 7건)

아카이빙된 사진을 갤러리 복원 없이 외부 앱에 1회성으로 붙여넣을 수 있는 시스템 클립보드 복사 기능:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-401`** | **P0** | Core/Security | `android_core_dev` | **FileProvider 및 캐시 경로 설정**: `AndroidManifest.xml`, `res/xml/file_paths.xml` | **Done** |
| **`CORE-402`** | **P0** | Core/Engine | `android_core_dev` | **ZIP 엔트리 무손실 캐시 추출 엔진**: `ZipArchiveEngineImpl.kt`, `ArchiveRepositoryImpl.kt` (Read-only 스트리밍) | **Done** |
| **`CORE-403`** | **P0** | Core/Util | `android_core_dev` | **클립보드 매니저 연동 및 캐시 클린업**: `ClipboardHelper.kt`, `ClipboardImageProvider.kt` 등록 | **Done** |
| **`UI-401`** | **P0** | UI/Viewer | `android_ui_dev` | **풀스크린 포토 뷰어 클립보드 복사 액션**: `FullScreenPhotoViewerDialog.kt` 상단 툴바 버튼 및 햅틱 | **Done** |
| **`UI-402`** | **P0** | UI/MVI | `android_ui_dev` | **ZIP 아카이브 뷰어 MVI 이벤트/스낵바 연동**: `ZipViewerScreen.kt`, `ZipViewerViewModel.kt` | **Done** |
| **`UI-403`** | **P1** | UI/Organizer | `android_ui_dev` | **아카이브 그리드 선택 모드 클립보드 복사 바텀 버튼**: `ZipViewerScreen.kt` | **Done** |
| **`REV-401`** | **P0** | QA/Review | `code-reviewer` | **외부 앱 붙여넣기 및 ZIP 원본 불변성 실기기 검증**: adb 클립보드 덤프 및 실기기 검증 | **Done** |

---

### 4. Sprint 1.5: Cleanup Hub Rework, Pinch Zoom & Archive Merge ✅ (총 9건 완료)

사장님의 신규 리워크 지시사항(메인 정리 허브 4탭, 하단 탭 명칭 개편, 스와이프 핀치 줌, 앨범 롱터치 선택 모드, 아카이브 병합/분기) 스프린트 태스크:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-501`** | **P0** | Core/Engine | `android_core_dev` | **ZipArchiveEngine 아카이브 병합(Append/Merge) 구현**: 기존 .zip에 사진 추가, 무결성 보존 및 Room DB 동기화 (`ZipArchiveEngine.kt`, `ArchiveRepositoryImpl.kt`) | **Done** |
| **`CORE-502`** | **P0** | Core/Engine | `android_core_dev` | **동일 아카이브 감지 및 자동 네이밍 넘버링 로직**: `archiveName (2).zip` 자동 생성 유틸 (`ZipArchiveEngine.kt`) | **Done** |
| **`CORE-503`** | **P0** | Core/Repo | `android_core_dev` | **월별 사진 및 카테고리별 사진 쿼리/그룹화 파이프라인**: `PhotoDao`, `PhotoRepositoryImpl` 월별 및 앨범/기타 분류 로직 | **Done** |
| **`UI-501`** | **P0** | UI/Nav | `android_ui_dev` | **하단 탭 메뉴 개편**: `[정리하기]`, `[앨범]`, `[스크린샷 정리]` 라우팅 및 아이콘 갱신 (`PocketShrinkNavHost.kt`) | **Done** |
| **`UI-502`** | **P0** | UI/Hub | `android_ui_dev` | **메인 정리 허브 프로토타입 구현**: 상단 "정리하기", 4개 서브탭(최근/월별/앨범/기타), 스와이프 진입 CTA (`CleanupHubScreen.kt`, `CleanupHubViewModel.kt`) | **Done** |
| **`UI-503`** | **P0** | UI/Viewer | `android_ui_dev` | **스와이프 사진 탭 시 핀치 줌 풀스크린 뷰어 구현**: `detectTransformGestures` 확대/축소/팬 제스처 (`FullScreenPhotoViewerDialog.kt`, `SwipeCardDeck.kt`) | **Done** |
| **`UI-504`** | **P0** | UI/Folder | `android_ui_dev` | **앨범 폴더 상세 사진 롱터치 선택 모드 전환**: `combinedClickable(onLongClick = ...)` 연동 (`FolderDetailScreen.kt`) | **Done** |
| **`UI-505`** | **P0** | UI/Archive | `android_ui_dev` | **아카이브 병합 vs 신규 분기 선택 다이얼로그/바텀시트 연동**: 기존 아카이브 감지 시 병합/분기 모달 표출 (`ZipArchiveBottomSheet.kt`) | **Done** |
| **`REV-501`** | **P0** | QA/Review | `code-reviewer` | **에뮬레이터 실기기 런타임 전수 검증**: 4탭 전환, 핀치 줌, 롱터치 선택, 2+2 압축 시 4장 보존 검증 | **Done** |

---

### 5. Sprint 1.6: Tesla Minimalist Style & Archive Auto-Backup 📋 (총 7건)

사장님의 12대 피드백 및 디자인 개선 지시사항에 따른 스프린트 태스크:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-601`** | **P0** | Core/DAO | `android_core_dev` | **폴더/앨범 스와이프 사진 로드 버그 수정**: `is_kept = 0` 필터 제거, `bucketId` 및 `folderName` 복합 매칭 (`PhotoDao.kt`, `PhotoRepositoryImpl.kt`, `SwipeViewModel.kt`) | **Done** ✅ |
| **`CORE-602`** | **P0** | Core/Backup | `android_core_dev` | **0장 폴더 삭제 시 아카이브 자동 백업 및 2-Way 복원 분기**: `/sdcard/pocketshrink/backup_archive/` 안전 이동, 안내 알림창 및 복원 다이얼로그 (`PhotoRepositoryImpl.kt`, `ArchiveRepositoryImpl.kt`) | **Done** ✅ |
| **`UI-601`** | **P0** | UI/Screen | `android_ui_dev` | **압축 보관함 우측 슬라이드 독립 화면 전환**: 상단 헤더 "압축 보관함", 하단 서브텍스트 "총 N개 · OOO KB 절감" (`ArchiveListScreen.kt`, `PocketShrinkNavHost.kt`) | **Done** ✅ |
| **`UI-602`** | **P0** | UI/Swipe | `android_ui_dev` | **스와이프 화면 UI 정제**: 새로고침 버튼 제거, 상단 중앙 카테고리명/진행 카운터(`0/0`) 배치, 하단 4대 액션 버튼 재배치(`삭제-Undo-이동-보관`) (`SwipeCleanupScreen.kt`) | **Done** ✅ |
| **`UI-603`** | **P0** | UI/Theme | `ui_ux_designer` | **Tesla 스타일 다크 테마 및 컴팩트 높이 적용**: Pitch Black/Dark Gray 팔레트, TopAppBar/NavigationBar 높이 축소 미니멀리즘 (`Theme.kt`, `Color.kt`) | **Done** ✅ |
| **`UI-604`** | **P0** | UI/Album | `android_ui_dev` | **Album 탭 명칭 개편 및 빈 폴더 '✕' 썸네일 적용**: 2번째 탭 'Album' 명칭, 빈 폴더 슬림한 회색 '✕' 아이콘 (`PocketShrinkNavHost.kt`, `FolderOrganizerScreen.kt`) | **Done** ✅ |
| **`UI-605`** | **P0** | UI/Defense | `android_ui_dev` | **0장 스와이프 진입 방어 및 빈 폴더 삭제 제안 다이얼로그**: 0장 시 안내 및 빈 폴더 삭제 여부 확인 연동 (`CleanupHubScreen.kt`, `FolderOrganizerScreen.kt`) | **Done** ✅ |
| **`REV-601`** | **P0** | QA/Review | `code-reviewer` | **에뮬레이터 실기기 런타임 전수 검증**: 12대 항목 실기기 터치 & 화면 캡처 전수 검증 완료 | **Done** ✅ |

---

### 6. Sprint 1.7: Tomorrow's Agenda & UX Refinements (To-Do) 🚀 (총 6건)

사장님의 5대 지시사항(2026-10-01 01:56 수립)에 따른 내일 착수 태스크 목록:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-701`** | **P0** | Core/Archive | `android_core_dev` | **기존 폴더에 풀기 시 폴더 선택기 다이얼로그 연동**: 현재 존재하는 사진 폴더(앨범) 중 선택해서 풀기 (`ArchiveListScreen.kt`, `FolderOrganizerViewModel.kt`) | **To-Do** ⏳ |
| **`CORE-702`** | **P0** | Core/Stats | `android_core_dev` | **정리하기 탭 상단 전체 장수/용량 명확화**: 모든 폴더 포함 전체 사진 총 장수 및 총 바이트 크기 집계 연동 (`PhotoDao.kt`, `CleanupHubViewModel.kt`) | **To-Do** ⏳ |
| **`UI-701`** | **P0** | UI/Viewer | `android_ui_dev` | **최근 사진 미리보기 터치 시 풀스크린 확대 뷰어**: `FullScreenPhotoViewerDialog` 연동 및 핀치 줌 지원 (`CleanupHubScreen.kt`) | **To-Do** ⏳ |
| **`UI-702`** | **P0** | UI/Layout | `android_ui_dev` | **정리하기 탭 앨범/기타폴더 3열 레이아웃 개편**: `GridCells.Fixed(3)` 통일 및 모던 카드 규격 맞춤 (`CleanupHubScreen.kt`) | **To-Do** ⏳ |
| **`UI-703`** | **P0** | UI/Album | `ui_ux_designer`<br>`android_ui_dev` | **앨범 롱터치 팝업 설명 텍스트 제거 및 컴팩트 높이 적용**: 불필요한 설명 제거 및 바텀시트 height 축소 (`FolderOrganizerScreen.kt`) | **To-Do** ⏳ |
| **`REV-701`** | **P0** | QA/Review | `code-reviewer` | **스프린트 1.7 에뮬레이터 실기기 런타임 전수 검증**: 5대 항목 터치 & 화면 캡처 전수 검증 | **To-Do** ⏳ |

---

### 7. Next Sprint (Sprint 2 Backlog) 🚀 (총 3건)

다음 스프린트(Sprint 2)에서 고도화할 P2 태스크 목록입니다:

| Task ID | 우선순위 | 작업 항목 | 담당 에이전트 | 비고 |
| :--- | :---: | :--- | :--- | :--- |
| **`DES-106`** | **P2** | 용량 절감 통계 대시보드 인터랙션 디자인 및 축하 Lottie 애니메이션 에셋 | `ui_ux_designer` | 스프린트 2 착수 예정 |
| **`CORE-107`**| **P2** | 스마트 사진 분석 엔진 (스크린샷, 유사 사진 클러스터링 알고리즘) | `android_core_dev` | 온디바이스 비전 분석 |
| **`UI-107`**  | **P2** | 실시간 절약 바이트 롤링 카운터 및 스토리지 점유율 원형 차트 화면 | `android_ui_dev` | 대시보드 화면 전용 |

---

## 🏷️ 에이전트별 업무 분장 및 최종 기여도

```
🎨 ui_ux_designer (기여율 100%)
  ├── DES-101 (Theme Tokens & Dark/Light System) [Done]
  ├── DES-102 (Swipe Card Deck & Undo Spec) [Done]
  ├── DES-103 (In-Folder Zip BottomSheet Spec) [Done]
  ├── DES-104 (Zip Viewer & Restore Spec) [Done]
  └── DES-105 (Folder Browser & DnD Spec) [Done]

⚙️ android_core_dev (기여율 100%)
  ├── CORE-101 (MediaStore Scoped Storage Scanner) [Done]
  ├── CORE-102 (Clean Architecture & Hilt DI) [Done]
  ├── CORE-103 (ZipArchiveEngine Core with Zip4j) [Done]
  ├── CORE-104 (Flow Progress & Worker Pipeline) [Done]
  ├── CORE-105 (Room DB Schema & DAOs) [Done]
  ├── CORE-106 (Streaming Zip Thumbnail Reader) [Done]
  └── FIX-001 (Pixel 7 Pro Crash Fix & Host GPU Tuning) [Done]

📱 android_ui_dev (기여율 100%)
  ├── UI-101 (M3 Theme Foundation) [Done]
  ├── UI-102 (SwipeCardDeck 60fps Motion) [Done]
  ├── UI-103 (Undo Floating Bar & Quick Assign) [Done]
  ├── UI-104 (Zip Compression BottomSheet Modal) [Done]
  ├── UI-105 (FolderOrganizerScreen & Multi-select) [Done]
  └── UI-106 (ZipViewerScreen & Selective Unzip) [Done]

📝 scrum_secretary (기여율 100%)
  ├── DOC-101 (Requirements Minutes & Backlog Breakdown) [Done]
  ├── DOC-102 (ADR-001: Zip Compression & Storage Policy) [Done]
  ├── DOC-103 (ADR-002: MVI Pattern Standard) [Done]
  └── DOC-104 (Sprint 1 Review & Artifact Audit) [Done]
```
