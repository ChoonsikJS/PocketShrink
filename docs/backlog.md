# 📋 Sprint & Project Backlog: PocketShrink (SideSnap)

본 문서는 **안드로이드 사진 정리/압축/폴더링 앱**의 요구사항, 사용자 스토리, 세부 태스크 및 진행 상태를 종합적으로 추적하는 프로젝트 백로그입니다.

---

## 📌 스프린트 상태 요약 (Sprint Status)

- **스프린트 명칭**: **Sprint 3.7 (앨범/폴더 3중 복제 노출 이슈 근본 해결)**
- **스프린트 기간**: 2026-10-07 (완료 ✅)
- **스프린트 달성률**: **100% 달성 완료 (총 4건 완료: `DEDUP-01`, `DEDUP-02`, `DEDUP-03`, `BUILD-01`)**
- **스프린트 성과 요약**:
  1. **MediaStoreScanner 단일 폴더 정규화 (`DEDUP-01`)**: 안드로이드 스토리지 경로 해시 파편화(`/storage/emulated/0/`, `/sdcard/`, `/storage/self/primary/`)를 `getCanonicalFolderKey`로 단일 통합하고 물리 폴더당 최다 사진을 가진 대표 Bucket ID로 정규화.
  2. **DB 레거시 중복 Bucket ID 자동 정리 & Flow 방어 (`DEDUP-02`)**: `getAllFolders()` Flow에서 동일 정규화 경로 기준 `distinctBy` 방어선 구축 및 `syncMediaStore()` 시 레거시 중복 Bucket ID 자동 삭제.
  3. **단위 테스트 100% 통과 입증 (`DEDUP-03`)**: `FolderDeduplicationTest`를 통해 다중 Bucket ID 폴더 병합, 정규화 키 추출, 용량/사진 수 무손실 보존 검증 완료.
  4. **최신 테스트 APK 빌드 및 바탕화면 배포 (`BUILD-01`)**: 사장님 PC 바탕화면에 `PocketShrink_테스트.apk` 즉시 내보내기 완료.

---

## 📊 진척률 대시보드 (Progress Metrics)

```
- [Sprint 2.3 (P0)]: [========================================] 100% (5/5 Done)
- [Sprint 2.4 (P0)]: [========================================] 100% (4/4 Done)
- [Sprint 2.5 (P0)]: [========================================] 100% (4/4 Done)
- [Total Project (with P2)]: [=======================================] 100% (59/59 Done)

• 🎨 UI/UX Design  : 8 / 8 Done (100%)
• ⚙️ Core / Arch    : 18 / 18 Done (100%)
• 📱 UI / Compose   : 20 / 20 Done (100%)
• 📝 Scrum / Doc    : 13 / 13 Done (100%)
```

---

## 🎯 에픽(Epic)별 달성 현황

| Epic ID | 에픽 명칭 | 상태 | 핵심 산출물 및 구현 클래스 |
| :--- | :--- | :---: | :--- |
| **EPIC 1** | **Media Scanner & Storage Engine** | **100% 달성** | `MediaStoreScanner`, `PhotoRepositoryImpl`, `AppDatabase` (v3) |
| **EPIC 2** | **Fluid Gesture Cleanup & Folder Management** | **100% 달성** | `SwipeCleanupScreen`, `FolderOrganizerScreen`, `SettingsScreen` |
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
- [x] **`SETUP-005`** ⚡ **[Jev AI Tool]** TypeSafe AI 'Jev' System One 초고속 백로그/에이전트 의사결정 트리아지 도구 구축 (`.agent/tools/jev-backlog-triage.mjs`, `/jev-triage`)
- [x] **`REQ-001`** 신규 요구사항(정리/압축/폴더링) 분석 및 회의록 작성 (`docs/meetings/2026-09-29-photo-cleanup-requirements.md`)
- [x] **`DOC-101`** 요구사항 분석 및 스프린트 백로그 상세 분해 (`docs/backlog.md`)
- [x] **`DOC-102`** [ADR-001] Zip4j 인폴더 압축 및 Scoped Storage 원자적 트랜잭션 기록 (`docs/adr/0001-in-folder-zip-compression-and-storage.md`)
- [x] **`DOC-103`** [ADR-002] MVI 아키텍처 및 StateFlow/SharedFlow 표준 채택 기록 (`docs/adr/0002-mvi-state-management.md`)
- [x] **`DOC-104`** 스프린트 1 구현 완료 검토 및 스프린트 리뷰 회의록 작성 (`docs/meetings/2026-09-29-sprint1-review.md`)
- [x] **`DOC-105`** [ADR-003] Superpowers 프레임워크 도입 및 4인 멀티 에이전트 통합 기록 (`docs/adr/0003-antigravity-superpowers-integration.md`)
- [x] **`DOC-106`** [ADR-004] TypeSafe Jev AI 기반 백로그 트리아지 및 에이전트 라우팅 도구 채택 기록 (`docs/adr/0004-typesafe-jev-ai-agent-routing.md`)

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

### 6. Sprint 1.7: UX Refinements & Folder Restore Picker ✅ (총 6건 완료)

사장님의 5대 지시사항(2026-10-01)에 따른 구현 및 에뮬레이터 실기기 전수 검증 완료:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-701`** | **P0** | Core/Archive | `android_core_dev` | **기존 폴더에 풀기 시 폴더 선택기 다이얼로그 연동**: 현재 존재하는 사진 폴더(앨범) 중 선택해서 풀기 (`ArchiveListScreen.kt`, `FolderOrganizerViewModel.kt`) | **Done** ✅ |
| **`CORE-702`** | **P0** | Core/Stats | `android_core_dev` | **정리하기 탭 상단 전체 장수/용량 명확화**: 모든 폴더 포함 전체 사진 총 장수 및 총 바이트 크기 집계 연동 (`PhotoDao.kt`, `CleanupHubViewModel.kt`) | **Done** ✅ |
| **`UI-701`** | **P0** | UI/Viewer | `android_ui_dev` | **최근 사진 미리보기 터치 시 풀스크린 확대 뷰어**: `FullScreenPhotoViewerDialog` 연동 및 핀치 줌 지원 (`CleanupHubScreen.kt`) | **Done** ✅ |
| **`UI-702`** | **P0** | UI/Layout | `android_ui_dev` | **정리하기 탭 앨범/기타폴더 3열 레이아웃 개편**: `GridCells.Fixed(3)` 통일 및 모던 카드 규격 맞춤 (`CleanupHubScreen.kt`) | **Done** ✅ |
| **`UI-703`** | **P0** | UI/Album | `ui_ux_designer`<br>`android_ui_dev` | **앨범 롱터치 팝업 설명 텍스트 제거 및 컴팩트 높이 적용**: 불필요한 설명 제거 및 바텀시트 height 축소 (`FolderContextMenuBottomSheet.kt`) | **Done** ✅ |
| **`REV-701`** | **P0** | QA/Review | `code-reviewer` | **스프린트 1.7 에뮬레이터 실기기 런타임 전수 검증**: 5대 항목 터치 & 화면 캡처 전수 검증 완료 | **Done** ✅ |

### 7. Sprint 1.8: Photo Viewer Carousel & Minimal Actions 🚀 (총 6건)

사장님의 4대 크게보기 화면 개선 지시사항(2026-10-01)에 따른 태스크 목록:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`UI-801`** | **P0** | UI/Viewer | `android_ui_dev` | **`FullScreenPhotoViewerDialog` 캐러셀(양옆 스와이프) 전환**: `HorizontalPager` 연동 및 1.0x 제스처 페이징 (`FullScreenPhotoViewerDialog.kt`) | **Done** ✅ |
| **`UI-802`** | **P0** | UI/Viewer | `android_ui_dev` | **상단 타이틀 `00/00` 및 미니멀 메타(경로·용량·해상도\n날짜) & 복사 버튼**: 파일명 숨김, 간결 경로 포맷팅, 클립보드 복사 (`FullScreenPhotoViewerDialog.kt`) | **Done** ✅ |
| **`UI-803`** | **P0** | UI/Actions| `ui_ux_designer`<br>`android_ui_dev` | **하단 중앙 무채색 폴더 이동 및 삭제 아이콘 바**: 텍스트 및 색상 없이 컴팩트한 모노크롬 액션 버튼 배치 (`FullScreenPhotoViewerDialog.kt`) | **Done** ✅ |
| **`CORE-801`**| **P0** | Core/Repo | `android_core_dev` | **뷰어 내 단일 사진 즉각 삭제 및 폴더 이동 파이프라인**: ViewModel 이벤트 및 콜백 처리 (`ClipboardHelper.kt`, `CleanupHubViewModel.kt`, `FolderDetailViewModel.kt`) | **Done** ✅ |
| **`UI-804`** | **P0** | UI/Screen | `android_ui_dev` | **정리하기(최근 사진) 및 앨범(폴더 상세) 다이얼로그 호출 파라미터 개편**: 사진 리스트 및 현재 클릭 인덱스 전달 (`CleanupHubScreen.kt`, `FolderDetailScreen.kt`) | **Done** ✅ |
| **`REV-801`** | **P0** | QA/Review | `code-reviewer` | **에뮬레이터 실기기 런타임 전수 검증**: 캐러셀 좌우 스와이프, 복사, 메타 텍스트, 폴더 이동, 삭제 동작 검증 | **Done** ✅ |

---

### 8. Sprint 1.9: Real Device Feedback & Settings 🚀 (총 7건 완료) ✅

사장님의 실기기 테스트 피드백 3대 이슈 해결 및 신규 요구사항(2026-10-01):

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-901`**| **P0** | Core/Storage | `android_core_dev` | **`DCIM`, `Download`, `Pictures` 3대 디렉토리 및 서브폴더 전수 스캔/관리 확장**: 빈 폴더 보존 및 서브폴더 관리 지원 (`PhotoRepositoryImpl.kt`, `MediaStoreScanner.kt`) | **Done** ✅ |
| **`CORE-902`**| **P0** | Core/Setting | `android_core_dev` | **`SettingsRepository` Preferences 기반 숨김 폴더 표시 옵션 영속화**: `showHiddenFolders` 기본값 false (`SettingsRepository.kt`, `SettingsRepositoryImpl.kt`) | **Done** ✅ |
| **`UI-901`**  | **P0** | UI/Settings  | `android_ui_dev` | **[설정] 탭 화면 구현 (`SettingsScreen.kt`, `SettingsViewModel.kt`)**: MD3 스타일 스토리지/폴더 설정 및 "숨김 폴더 표시" 토글 스위치 | **Done** ✅ |
| **`UI-902`**  | **P0** | UI/Nav       | `android_ui_dev` | **하단 네비게이션 4개 탭 개편**: [정리하기]-[앨범]-[스크린샷 정리]-[설정] 탭 추가 및 라우트 연결 (`PocketShrinkNavHost.kt`) | **Done** ✅ |
| **`UI-903`**  | **P0** | UI/Swipe     | `android_ui_dev` | **휴지통 삭제 확인 팝업 및 상태 동기화/알림 피드백 보강**: "선택한 N장 완전 삭제" 버튼, 확인 다이얼로그, 즉각 상태 클리어 & 토스트 피드백 (`SwipeCleanupScreen.kt`, `SwipeViewModel.kt`) | **Done** ✅ |
| **`UI-904`**  | **P0** | UI/Album     | `android_ui_dev` | **앨범 및 정리하기 화면 숨김 폴더 필터링 연동**: 토글 값에 따라 `.` 시작 폴더 숨김/표시 동적 반응 (`FolderOrganizerViewModel.kt`, `CleanupHubViewModel.kt`) | **Done** ✅ |
| **`REV-901`** | **P0** | QA/Review    | `code-reviewer` | **에뮬레이터 및 빌드 전수 검증**: 3대 폴더 스캔, 휴지통 삭제 피드백, 설정 탭 숨김 폴더 토글 실기기 검증 | **Done** ✅ |

---

### 9. Sprint 2.0: DCIM Primary Album & Favorites Recognition 🚀 (총 4건 완료) ✅

사장님의 DCIM 기본 사진첩 자동 분류 및 즐겨찾기 가상 앨범 연동 지시사항(2026-10-01):

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-910`**| **P0** | Core/Folder  | `android_core_dev` | **DCIM 기본 사진첩 앨범 분류 전수 확장**: `DCIM/` 및 모든 서브폴더를 기본 사진첩(시스템 앨범)으로 자동 분류 (`CleanupHubViewModel.kt`) | **Done** ✅ |
| **`CORE-911`**| **P0** | Core/Scanner | `android_core_dev` | **Android 11+ `MediaStore.Images.Media.IS_FAVORITE` 즐겨찾기 스캔**: MediaStore 쿼리 프로젝션 및 엔티티 매핑 (`MediaStoreScanner.kt`, `Photo.kt`, `PhotoEntity.kt`) | **Done** ✅ |
| **`CORE-912`**| **P0** | Core/DB      | `android_core_dev` | **즐겨찾기 Room DB v3 마이그레이션 & 가상 버킷 브릿지**: `is_favorite` 인덱스, DAO 쿼리, `favorites_virtual` 버킷 연동 (`PhotoDao.kt`, `PhotoRepositoryImpl.kt`, `AppDatabase.kt`) | **Done** ✅ |
| **`UI-910`**  | **P0** | UI/Album     | `android_ui_dev` | **"⭐ 즐겨찾는 사진" 가상 앨범 최상단 표출 & 폴더 정리/스와이프 연동**: 앨범 탭 최우선 노출 및 상세 조회/정리 연동 (`CleanupHubViewModel.kt`, `FolderDetailViewModel.kt`) | **Done** ✅ |
| **`REV-910`** | **P0** | QA/Review    | `code-reviewer` | **에뮬레이터 및 런타임 전수 검증**: 65개 전체 단위 테스트 통과, 4탭 전환/DCIM 폴더/숨김 토글/즐겨찾기 검증 | **Done** ✅ |

---

### 10. Sprint 2.1: Safe Viewport Card Bounding & Full Image Fit 🚀 (총 4건 완료) ✅

사장님의 스와이프 카드 크기 및 위아래 가림/잘림 해결 지시사항(2026-10-01):

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`UI-920`**  | **P0** | UI/Deck      | `android_ui_dev` | **`SwipeCardDeck` 안전 뷰포트(`BoxWithConstraints`) 동적 바운딩**: 가용 높이 90%, 너비 88% 상한선 계산으로 상단바/하단아이콘 절대 침범 방지 (`SwipeCardDeck.kt`) | **Done** ✅ |
| **`UI-921`**  | **P0** | UI/Image     | `ui_ux_designer`<br>`android_ui_dev` | **`ContentScale.Fit` 및 다크 서페이스 레터박스 적용**: 원본 종횡비 온전 유지, 사진 상하좌우 잘림 0% 무손실 뷰잉 (`SwipeCardDeck.kt`) | **Done** ✅ |
| **`UI-922`**  | **P0** | UI/Layout    | `android_ui_dev` | **`SwipeCleanupScreen` 상하단 안전 여백 재조정 & 스택 오프셋 상향(-6dp) 최적화**: 하단 버튼 바 및 Undo 플로팅 바와의 간격 완벽 분리 (`SwipeCleanupScreen.kt`, `SwipeCardDeck.kt`) | **Done** ✅ |
| **`REV-920`** | **P0** | QA/Review    | `code-reviewer` | **에뮬레이터 런타임 전수 검증**: 세로 스크린샷 및 정사각형 사진 위아래 잘림 없음, 스와이프 시 하단 버튼 침범 없음 검증 완료 | **Done** ✅ |

---

### 11. Sprint 2.2: Instant Photo Loading & Settings Customization 🚀 (총 6건 완료) ✅

사장님의 사진 로딩 딜레이 해결 및 설정 탭 2대 신규 기능 탑재 지시사항(2026-10-01):

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-930`**| **P0** | Core/Perf    | `android_core_dev` | **초고속 로딩 및 Stale-While-Revalidate 캐시 인프라**: Coil 25% Heap 메모리 캐시 & 250MB 디스크 캐시, Room DB 0.01초 즉시 렌더링 + 백그라운드 MediaStore 동기화 (`PocketShrinkApplication.kt`, `SwipeViewModel.kt`) | **Done** ✅ |
| **`CORE-931`**| **P0** | Core/Archive | `android_core_dev` | **압축 파일 기본 저장 경로 모드 확장**: `IN_FOLDER` vs `DEDICATED_FOLDER` (`/sdcard/PocketShrink/Archives/`) 자동 생성 및 라우팅 (`SettingsRepository.kt`, `ArchiveRepositoryImpl.kt`) | **Done** ✅ |
| **`CORE-932`**| **P0** | Core/Filter  | `android_core_dev` | **정리 제외 폴더(보호 폴더) 영속화 및 스와이프 필터링**: `excludedBucketIds` 영속화 및 스와이프 덱 제외 처리 (`SettingsRepositoryImpl.kt`, `SwipeViewModel.kt`) | **Done** ✅ |
| **`UI-930`**  | **P0** | UI/Settings  | `android_ui_dev` | **[설정] 탭 압축 저장 위치 선택 다이얼로그**: `ArchiveLocationDialog`, RadioButton 2종 선택, 즉시 서브타이틀 갱신 및 토스트 알림 (`SettingsScreen.kt`, `SettingsViewModel.kt`) | **Done** ✅ |
| **`UI-931`**  | **P0** | UI/Settings  | `android_ui_dev` | **[설정] 탭 정리 제외 폴더 관리 바텀시트**: `ExcludedFoldersBottomSheet`, 기기 내 전체 폴더 체크리스트, "N개 폴더 보호 중" 실시간 뱃지 (`SettingsScreen.kt`) | **Done** ✅ |
| **`REV-930`** | **P0** | QA/Review    | `code-reviewer` | **에뮬레이터 런타임 및 단위 테스트(66개 통과) 전수 검증**: 진입 0.01초 로딩, 압축 모드 변경, 1번 폴더 제외 후 스와이프 덱 사진수(107->102장) 필터링 검증 완료 | **Done** ✅ |

---

### 12. Sprint 2.3: Trash Review Selection Cancel & Safe Restoration (구현 완료 ✅)

사용자 피드백에 따른 '삭제 대기 사진 검토에서 선택 취소 및 안전 보관 복원' 신규 기능 구현:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`REQ-230`** | **P0** | Scrum/Req | `scrum_secretary` | **선택 취소 및 안전 복원 요구사항 분석 및 회의록 작성**: 대량 검토 피로도 해소, 선택 취소 항목 라이프사이클 명세 (`docs/meetings/2026-10-01-sprint2.3-trash-review-selection-cancel-plan.md`) | **Done** ✅ |
| **`DES-230`** | **P0** | UI/Design  | `ui_ux_designer` | **UI/UX 상세 명세 및 와이어프레임 설계**: [전체 선택/해제] 1-Tap 스마트 토글, 듀얼 스마트 액션 바([🗑️ 완전 삭제] vs [↩️ 삭제 취소(보관)]), 썸네일 그리드 딤(Dim) 처리 및 [보관] 뱃지 설계 (`docs/design/trash-review-selection-cancel-spec.md`) | **Done** ✅ |
| **`CORE-230`**| **P0** | Core/Repo  | `android_core_dev` | **Room DB 복원 쿼리 및 PhotoRepository 파이프라인**: `PhotoDao.restorePhotosFromTrash(ids)`, `PhotoRepository.restoreFromTrash(ids)` 도메인 구현 (`PhotoDao.kt`, `PhotoRepositoryImpl.kt`) | **Done** ✅ |
| **`UI-230`**  | **P0** | UI/Sheet   | `android_ui_dev` | **`BatchTrashReviewBottomSheet` 듀얼 액션 바 및 토글 연동**: `SwipeContract.kt` 이벤트(`CancelTrashForPhotos`), 1-Tap 스마트 토글, 딤 처리 및 [보관] 뱃지, 상태별 가변 액션 바 연동 (`SwipeCleanupScreen.kt`, `SwipeViewModel.kt`) | **Done** ✅ |
| **`REV-230`** | **P0** | QA/Review  | `code-reviewer` | **단위 테스트 및 빌드 검증**: 전체 해제/선택 토글, 개별 선택 취소 후 삭제 시 미선택 사진 안전 보관 검증 완료 (`BUILD SUCCESSFUL`) | **Done** ✅ |
 
 ---

### 13. Sprint 2.4: Smart Compression Q92 Engine & Transparent Modal UI (구현 완료 ✅)

사장님의 압축 원리 팩트체크 및 인물 사진 실측 기반 Q92 최종 결정 및 구현(2026-10-02):

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`DOC-240`** | **P0** | Scrum/Req | `scrum_secretary` | **압축 원리 팩트체크 회의록 및 Q92 결정 기록**: 실측 인물 사진 4단 비교 및 사장님 결정 기록 (`docs/meetings/2026-10-02-sprint2.4-q92-smart-compression.md`) | **Done** ✅ |
| **`CORE-240`**| **P0** | Core/Engine| `android_core_dev` | **`ZipArchiveEngine` 스마트 압축 JPEG Quality 80 ➔ 92 상향**: `Bitmap.compress(Bitmap.CompressFormat.JPEG, 92, baos)` 적용 및 압축 엔진 단위 테스트 | **Done** ✅ |
| **`UI-240`**  | **P0** | UI/Modal   | `ui_ux_designer`<br>`android_ui_dev` | **`ZipArchiveBottomSheet` 프리셋 설명 팩트 교정 및 정직한 안내 캡션**: 기본 ZIP(~45% 과장 삭제, 무손실 명시), 스마트 경량화(Q92 최적화, 손실 압축 투명 안내) | **Done** ✅ |
| **`REV-240`** | **P0** | QA/Review  | `code-reviewer` | **실제 디바이스 Q92 압축 실행 검증**: 디스크 파일 크기, 해상도 유지 및 화질 뭉개짐 방지 전수 검증 | **Done** ✅ |

---

### 14. Sprint 2.5: Folder Photo Loading & Multi-Fallback Sync (구현 완료 ✅)

폴더 내 사진 로딩 실패 버그 해결 및 다중 폴백 동기화 파이프라인(2026-10-02):

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-250`**| **P0** | Core/DAO   | `android_core_dev` | **`PhotoDao` & `ArchiveDao` 3중 폴백 쿼리 확장**: `bucket_id` + `bucket_name` + `file_path` 다중 매칭으로 합성 해시 불일치 해결 (`PhotoDao.kt`, `ArchiveDao.kt`) | **Done** ✅ |
| **`CORE-251`**| **P0** | Core/Sync  | `android_core_dev` | **`syncFolderPhotos` 및 `scanPhysicalFolders` 실측 동기화**: 미색인 디스크 사진 Room DB 즉시 삽입 및 `MediaScannerConnection` 등록 (`PhotoRepositoryImpl.kt`) | **Done** ✅ |
| **`UI-250`**  | **P0** | UI/Folder  | `android_ui_dev` | **`FolderDetailViewModel` & 라우트 인코딩 안전화**: URL 디코딩, 폴더명 전달 및 진입 시 백그라운드 색인 동기화 (`FolderDetailViewModel.kt`, `PocketShrinkNavHost.kt`) | **Done** ✅ |
| **`TEST-250`**| **P0** | QA/Test    | `android_core_dev` | **단위 테스트 및 APK 빌드 검증**: `FolderDetailPhotoQueryTest` 작성 및 `./gradlew testDebugUnitTest` 전수 통과, APK 바탕화면 배포 (`PocketShrink_테스트.apk`) | **Done** ✅ |

---

### 15. Sprint 3.0: Kept Photos Hub & Daily Stability Backlog (Sprint 3.1 완료 통합) ✅

사장님 지시사항 기반 사전 리스트업이었으며, **Sprint 3.1(CORE-310~312, FEAT-301~303)에서 100% 구현 및 전수 검증 완료**되었습니다:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 내용 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`FEAT-301`**| **P0** | UI/Core    | `android_core_dev`<br>`android_ui_dev` | **스크린샷 정리 보관 사진 재노출 방지 및 전용 보관함 신설**: 스크린샷 정리 시 우측 스와이프(보관) 사진 덱 재진입 방지(`is_kept` 제외) 및 보관된 스크린샷 뷰어 연동 | **Done (Sprint 3.1)** ✅ |
| **`FEAT-302`**| **P0** | UI/Album   | `ui_ux_designer`<br>`android_ui_dev` | **앨범 탭 상단 '보관된 사진' & '보관된 스크린샷' 모음 바 신설**: 최근/월별/앨범/기타폴더 스와이프 보관 사진을 앨범 탭 상단에 바(배너) 형태로 집계 표시 (`FolderOrganizerScreen`) | **Done (Sprint 3.1)** ✅ |
| **`FEAT-303`**| **P0** | UI/Viewer  | `android_ui_dev` | **전체화면 사진 뷰어 우측 상단 '클립보드에 복사' 아이콘 탑재**: 스와이프창 및 앨범창에서 사진을 탭해 전체화면으로 볼 때 우측 상단 툴바에 클립보드 복사 아이콘 추가 및 클립보드 저장 지원 | **Done (Sprint 3.1)** ✅ |
| **`FIX-304`** | **P0** | Core/Bug   | `android_core_dev` | **정리하기 탭 새로고침 버튼 터치 시 앱 셧다운/크래시 해결**: `last_scanned_session_id` O(1) 원자적 동기화로 SQLite 999 파라미터 크래시 원천 박멸 | **Done (Sprint 3.1)** ✅ |
| **`FIX-305`** | **P0** | Core/UI    | `android_core_dev`<br>`android_ui_dev` | **폴더/앨범 목록에 사진 수 '0장'으로 표기되는 카운팅 불일치 버그 수정**: 폴더 사진 수 실측 카운팅 동기화 및 Sprint 3.6 실시간 Reactive 집계로 완벽 해결 | **Done (Sprint 3.1/3.6)** ✅ |

---

### 16. Sprint 3.1: Zero-Latency Core Sync & Brand Identity System 🚀 (100% 달성 완료 ✅)

사장님-코어엔지니어(`ae3dcce7`) 및 사장님-디자이너(`9b2a933c`) 심층 세션을 종합하여 수립된 마스터 스프린트:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`CORE-310`**| **P0** | Core/DB      | `android_core_dev` | **Room DB `last_scanned_session_id` 컬럼 추가 및 O(1) 원자적 삭제 동기화**: SQLite 999 파라미터 한도 크래시(`FIX-304`) 원천 박멸 (`PhotoEntity.kt`, `PhotoDao.kt`, `AppDatabase.kt`) | **Done** ✅ |
| **`CORE-311`**| **P0** | Core/Sync    | `android_core_dev` | **2단계 제로 레이턴시 무중단 동기화 엔진**: Step 1 최근 30장 선제 캐시 방출 ➔ Step 2 백그라운드 델타 스캔 (`MediaStoreScanner.kt`, `PhotoRepositoryImpl.kt`, `CleanupHubViewModel.kt`) | **Done** ✅ |
| **`CORE-312`**| **P0** | Core/Folder  | `android_core_dev` | **폴더 사진 수 실측 카운팅 동기화 (`FIX-305`)**: 겉면 0장 표기 버그 해결 및 디스크 실측 1:1 매핑 (`PhotoRepositoryImpl.kt`) | **Done** ✅ |
| **`UI-310`**  | **P0** | UI/Motion    | `ui_ux_designer`<br>`android_ui_dev` | **슈링크 프레임 스프링 팝 로딩 화면 구현 (`FEAT-306`)**: 텍스트 없는 퓨어 블랙 + 세라믹 회백색 심볼 0.6초 스프링 팝 펄스 애니메이션 (`PocketShrinkLoadingScreen.kt`) | **Done** ✅ |
| **`UI-311`**  | **P0** | UI/Progress  | `ui_ux_designer`<br>`android_ui_dev` | **4dp 플로팅 캡슐 미니 프로그레스바 (`FEAT-307`)**: 상단 16dp 여백, 세라믹 회백색 ➔ 클린 민트 그라디언트 캡슐 바 (`FloatingCapsuleProgressBar.kt`, `SwipeCleanupScreen.kt`) | **Done** ✅ |
| **`RES-310`** | **P0** | UI/Asset     | `ui_ux_designer`<br>`android_ui_dev` | **퓨어 미니멀 Adaptive 앱 아이콘 리소스 구축 (`FEAT-308`)**: 딥 옵시디언 블랙 배경 + 세라믹 회백색 슈링크 프레임 벡터 (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`) | **Done** ✅ |
| **`FEAT-303`**| **P1** | UI/Viewer    | `android_ui_dev` | **전체화면 사진 뷰어 우측 상단 '클립보드에 복사' 아이콘 탑재**: 상단 툴바에 복사 버튼 및 시스템 클립보드 즉시 저장 | **Done** ✅ |
| **`FEAT-301`**| **P1** | UI/Core      | `android_core_dev`<br>`android_ui_dev` | **스크린샷 정리 보관 사진 재노출 방지 (`is_kept`) 및 전용 보관함 뷰어 신설** | **Done** ✅ |
| **`FEAT-302`**| **P1** | UI/Album     | `ui_ux_designer`<br>`android_ui_dev` | **앨범 탭 상단 '보관된 사진' & '보관된 스크린샷' 모음 바 신설** | **Done** ✅ |
| **`REV-310`** | **P0** | QA/Review    | `code-reviewer` | **전체 단위 테스트 통과 및 실기기(Pixel 7 Pro) 런타임 무결성 검증** | **Done** ✅ |

---

### 17. Sprint 3.4: Adaptive Layout & Large Screen Support (Tablet/Foldable) 📐 (총 7건 완료)

TypeSafe AI Jev System One 아키텍처 판단(`optimal_min_cell_size: 105.dp`, `navigation_adaptivity: ADAPTIVE_RAIL_AND_BOTTOM_BAR`) 기반 대화면 반응형 그리드 및 MD3 적응형 레이아웃 구축:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`ADAPT-01`** | **P0** | UI/Compose | `android_ui_dev` | **폴더 브라우저 적응형 그리드 개편**: `GridCells.Adaptive(minSize = 105.dp)` 및 `GridItemSpan(maxLineSpan)` (`FolderOrganizerScreen.kt`) | **Done** ✅ |
| **`ADAPT-02`** | **P0** | UI/Compose | `android_ui_dev` | **무압축 ZIP 스트리밍 뷰어 적응형 그리드**: `GridCells.Adaptive(minSize = 105.dp)` (`ZipViewerScreen.kt`) | **Done** ✅ |
| **`ADAPT-03`** | **P0** | UI/Compose | `android_ui_dev` | **클린업 허브 적응형 그리드 및 동적 청크**: `(screenWidthDp / 105).coerceIn(3, 8)` 및 `FolderGridSection` 적응형 변환 (`CleanupHubScreen.kt`) | **Done** ✅ |
| **`ADAPT-04`** | **P0** | UI/Compose | `android_ui_dev` | **폴더 상세 사진 그리드 동적 청크**: 화면 폭 기반 동적 컬럼 수 계산 및 균등 Spacing (`FolderDetailScreen.kt`) | **Done** ✅ |
| **`ADAPT-05`** | **P0** | UI/Compose | `android_ui_dev` | **삭제 검토 바텀시트 적응형 그리드**: `GridCells.Adaptive(minSize = 105.dp)` (`SwipeCleanupScreen.kt`) | **Done** ✅ |
| **`ADAPT-06`** | **P0** | UI/Nav | `android_ui_dev` | **대화면 MD3 NavigationRail 적응형 네비게이션**: 폭 600dp 이상 좌측 `NavigationRail`, 폰 하단 `NavigationBar` 자동 분기 (`PocketShrinkNavHost.kt`) | **Done** ✅ |
| **`ADAPT-07`** | **P0** | Tool/Jev | `scrum_secretary` | **Jev AI 적응형 아키텍처 판단 커맨드 탑재**: `node .agent/tools/jev-backlog-triage.mjs adaptive` (`jev-backlog-triage.mjs`) | **Done** ✅ |

---

### 18. Sprint 3.5: Swipe Gesture Recovery & Screenshot Batch Auto-Paging ⚡ (총 4건 완료)

사장님 피드백(스와이프 제스처 먹통 버그 해결 및 스크린샷 300장 배치 상향/삭제 검토 후 자동 연속 로드) 반영 완료:

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 작업 명칭 및 세부 파일 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`SWIPE-01`** | **P0** | UI/Touch | `android_ui_dev` | **스와이프 제스처 엔진 클로저 버그 해결**: `onDragEnd`에서 컴포저블 스코프 0.0f 대신 실시간 동적 상태(`currentBaseX + currentDeltaX`) 직접 평가 및 140ms 퇴장/Snap Back 정상화 (`SwipeCardDeck.kt`) | **Done** ✅ |
| **`SWIPE-02`** | **P0** | Core/DAO | `android_core_dev` | **스크린샷 쿼리 배치 단위 300장 상향**: 기본 150장 ➔ 300장 상향 (`PhotoRepository.kt`, `PhotoDao.kt`) | **Done** ✅ |
| **`SWIPE-03`** | **P0** | UI/MVI | `android_ui_dev` | **삭제 검토 우선 오픈 & 다음 배치 자동 연속 로드**: 덱 소진 시 삭제 대기 사진이 있으면 바텀시트 자동 오픈, 삭제 확정 시 다음 300장 자동 로드 (`SwipeViewModel.kt`) | **Done** ✅ |
| **`SWIPE-04`** | **P0** | QA/Test | `android_core_dev` | **단위 테스트 및 빌드 검증**: 배치 완료 자동 오픈 및 다음 배치 로드 단위 테스트 2건 통과, 전체 67개 단위 테스트 및 assembleDebug 통과 (`SwipeTrashReviewLogicTest.kt`) | **Done** ✅ |

---

### 19. Sprint 3.6 (앨범 실시간 동기화, 압축 백그라운드 UX, 폴더 정리 다이얼로그) 🚀 (총 4건 완료)

사장님 피드백 3건(앨범 사진 수 실시간 동기화, 압축 백그라운드 진행 바, 전수 압축 시 폴더 정리 다이얼로그) 반영 및 코드리뷰 최종 승인 완료:

| Task ID | 우선순위 | 분야 | 담당 에이전트 | 작업 항목 및 기술 명세 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`SYNC-01`** | **P0** | Core/DB | `android_core_dev` | **앨범 목록 사진 수 실시간 Reactive 집계**: `FolderDao` 및 `PhotoRepositoryImpl`에서 `folders`와 유효 `photos`를 조인하여 진입 전에도 0ms 즉각 사진 개수 및 커버 사진 동기화 | **Done** ✅ |
| **`COMP-01`** | **P0** | Core/UX | `android_core_dev` | **전역 압축 진행률 관리자(`ArchiveProgressManager`) 구축**: `onProgress` 연동, 싱글톤 상태 홀더로 진행률(%, 파일수, 파일명) 및 최소화 상태 관리 (StateFlow.update 원자적 동시성 보장) | **Done** ✅ |
| **`COMP-02`** | **P0** | UI/Comp | `android_ui_dev` | **실시간 진행률 팝업 & 하단 미니 플로팅 캡슐 바 구현**: '백그라운드로 전환' 버튼 클릭 시 팝업 닫히고 하단 미니 바로 전환되어 다른 화면 탐색 가능 | **Done** ✅ |
| **`CLEAN-01`**| **P0** | Storage/UI | `android_core_dev` + `android_ui_dev` | **폴더 전수 압축 시 팟샤 폴더 이동 및 빈 폴더 삭제 다이얼로그**: 전체 사진 압축 시 원본 폴더 삭제 & ZIP을 `PocketShrink/Archives`로 이동하는 확인 다이얼로그 및 파이프라인 (AppResult 에러 핸들링 및 안전 삭제) | **Done** ✅ |

---

### 20. Sprint 3.7: 앨범/폴더 3중 복제 노출 이슈 근본 해결 ⚡ (100% 달성 완료 ✅)

사장님 피드백(카메라/스크린샷 폴더 등이 3개씩 복제되어 나타나는 현상 원인 규명 및 근본 해결) 완료:

| Task ID | 우선순위 | 분야 | 담당 에이전트 | 작업 항목 및 기술 명세 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`DEDUP-01`** | **P0** | Core/Scanner | `android_core_dev` | **MediaStoreScanner 단일 폴더 정규화**: `photos.groupBy { getCanonicalFolderKey(it) }` 정규화 키 추출 및 물리 디렉토리당 최다 사진 Bucket ID 1건으로 대표 그룹화 (`MediaStoreScanner.kt`) | **Done** ✅ |
| **`DEDUP-02`** | **P0** | Core/DB | `android_core_dev` | **DB 레거시 중복 폴더 정리 & Flow 방어**: `getAllFolders()` Flow에서 동일 폴더 `distinctBy` 적용 및 `syncMediaStore()` 시 레거시 중복 Bucket ID 자동 제거, `deleteFoldersByIds` DAO 추가 (`PhotoRepositoryImpl.kt`, `FolderDao.kt`) | **Done** ✅ |
| **`DEDUP-03`** | **P0** | QA/Test | `android_core_dev` | **단위 테스트 작성 및 검증**: 다중 Bucket ID 폴더 병합, 정규화 키, 상대 경로 추출 및 Flow 중복 제거 단위 테스트 100% 통과 입증 (`FolderDeduplicationTest.kt`) | **Done** ✅ |
| **`BUILD-01`** | **P0** | Build/Deploy | `android_core_dev` | **최신 APK 빌드 & 바탕화면 배포**: `./gradlew assembleDebug` 빌드 및 사장님 PC 바탕화면(`PocketShrink_테스트.apk`) 즉시 내보내기 | **Done** ✅ |

---

### 21. Sprint 3.9: 13대 UI 렉/프레임 드랍/ANR 병목 전면 해소 ⚡ (100% 달성 완료 ✅)

사장님 지시("코드리뷰해서 렉 취약점 찾아봐" ➔ "다 진행해" ➔ 2차 "진행") 13대 취약점 전면 해결 완료:

| Task ID | 우선순위 | 분야 | 담당 에이전트 | 작업 항목 및 기술 명세 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`PERF-01`** | **P0** | UI/Image | `android_ui_dev` | **Coil 전역 및 화면별 crossfade(false) 통일**: 고주사율(120Hz) 스크롤 시 알파 블렌딩 오버헤드 원천 제거 (`PocketShrinkApplication.kt`, `CleanupHubScreen.kt`, `FolderOrganizerScreen.kt`, `SwipeCleanupScreen.kt`) | **Done** ✅ |
| **`PERF-02`** | **P0** | Core/DB | `android_core_dev` | **Room 쿼리 비인덱스 풀 스캔 제거**: `FolderDao`의 bucket_name 매칭 OR 조건 제거 및 bucket_id 인덱스 직결 조인, `PhotoDao` 와일드카드 LIKE 풀 스캔 제거 (`FolderDao.kt`, `PhotoDao.kt`) | **Done** ✅ |
| **`PERF-03`** | **P0** | Core/Arch | `android_core_dev` | **정리하기 탭 CPU 백그라운드 분리**: 5개 Flow 결합 및 수천 장 사진의 월별 그룹화/정렬을 워커 스레드로 이관 (`flowOn(Dispatchers.Default)`) | **Done** ✅ |
| **`PERF-04`** | **P0** | UI/Compose | `android_ui_dev` | **폴더 상세 썸네일 컴포저블 분리**: 사진 체크/선택 시 전체 그리드 리컴포지션 방지 격리 컴포저블 (`PhotoGridThumbnailItem`) | **Done** ✅ |
| **`PERF-05`** | **P0** | Core/DB | `android_core_dev` | **SQLite Write Lock 독점 방지 & syncMutex**: `syncMutex.tryLock()`으로 중복 스캔 차단, `entities.chunked(300)` 청킹 트랜잭션으로 UI 쿼리 기아 해소 (`PhotoRepositoryImpl.kt`) | **Done** ✅ |
| **`PERF-06`** | **P0** | UI/Gesture | `android_ui_dev` | **전체화면 뷰어 드래그/줌 제스처 최적화**: 닫기 드래그 시 고빈도 코루틴 launch 제거, 핀치 줌 시 다이얼로그 전체 Recomposition 차단 (`FullScreenPhotoViewerDialog.kt`) | **Done** ✅ |
| **`PERF-07`** | **P0** | Core/Perf | `android_core_dev` | **날짜 포맷팅 GC Churn 제거**: 1만 번의 `SimpleDateFormat` 호출을 일자별 `dayKey` 기반 O(1) 캐시 캘린더 연산으로 최적화 (`CleanupHubViewModel.kt`) | **Done** ✅ |
| **`PERF-08`** | **P0** | Core/DB | `android_core_dev` | **폴더 커버 서브쿼리용 복합 커버링 인덱스 구축**: `Index(["bucket_id", "is_trash_pending", "is_archived", "date_taken_epoch_ms"])` 추가 및 DB v5 마이그레이션 (`PhotoEntity.kt`, `AppDatabase.kt`, `AppModule.kt`) | **Done** ✅ |
| **`PERF-09`** | **P0** | Build/Deploy | `android_core_dev` | **전체 단위 테스트 100% 통과 & 최신 APK 바탕화면 배포**: 27개 단위 테스트 통과 및 `PocketShrink_테스트.apk` 바탕화면 갱신 완료 | **Done** ✅ |

---

### 22. Sprint 4.0: 버그 전수조사 및 백그라운드 알림 안정화 🛡️ (완료 ✅)

사용자 피드백 및 전수 코드 감사 결과 식별된 결함 조치 및 압축/복원 원자적 롤백 강화 목록:

| Task ID | 우선순위 | 분야 | 담당 에이전트 | 작업 항목 및 기술 명세 | 상태 |
| :--- | :---: | :---: | :--- | :--- | :---: |
| **`NOTIF-01`** | **P0** | Core/Notif | `android_core_dev` | **Android 13+ `POST_NOTIFICATIONS` 런타임 권한 요청 누락 해결**: 미디어/전체파일 권한이 있더라도 노티피케이션 권한이 승인되지 않았으면 독립적으로 런타임 권한 다이얼로그 호출 (`MainActivity.kt`) | **Done** ✅ |
| **`NOTIF-02`** | **P0** | Core/Service | `android_core_dev` | **`ArchiveCompressionService` 초기 유휴 State 수집 시 즉시 자폭(`stopSelf`) 방지**: 초기 `isCompressing=false` 시 즉각 종료되지 않고, 실제로 작업 시작 후 완료 전이 시에만 종료하도록 상태 가드 (`ArchiveCompressionService.kt`) | **Done** ✅ |
| **`NOTIF-03`** | **P0** | Core/Service | `android_core_dev` | **백그라운드 상태에서 `startService(ACTION_STOP)` 호출 시 `IllegalStateException` 방지**: 외부 인텐트 방식 대신 StateFlow 기반 자체 종료로 전환 (`ArchiveCompressionService.kt`) | **Done** ✅ |
| **`OOM-01`** | **P0** | Core/Engine | `android_core_dev` | **ZIP 썸네일 디코딩 시 `readBytes()` 힙 적재 제거**: `inJustDecodeBounds` 측정 후 `inSampleSize` 적용한 서브샘플링 스트림 디코딩으로 대용량 사진 OOM 원천 차단 (`ZipArchiveEngine.kt`) | **Done** ✅ |
| **`ROLLBACK-01`** | **P0** | Core/Engine | `android_core_dev` | **아카이브 압축 실패 시 원자적 롤백 & 복원 실패 시 부분 복원 파일 롤백 삭제**: 임시 파일 파기 및 실패 시 복원된 잔여 파일 자동 정리 (`ZipArchiveEngine.kt`) | **Done** ✅ |
| **`SWIPE-01`** | **P1** | UI/Gesture | `android_ui_dev` | **위로 스와이프(폴더 바텀시트) 외부 취소 시 카드 오프셋 원위치 복원**: `DismissFolderAssignSheet` 시 상단 오프셋을 `0f`로 복원하여 덱 프리징 해결 (`SwipeCardDeck.kt`, `SwipeViewModel.kt`) | **Done** ✅ |
| **`SWIPE-02`** | **P1** | UI/Undo | `android_core_dev` | **위로 스와이프(폴더 이동) 후 실행 취소(Undo) 시 DB/파일 버킷 원복 누락 해결**: `UndoRecord`에 이전 버킷 보존 및 복원 시 `movePhotoToBucket` 역실행 (`SwipeViewModel.kt`) | **Done** ✅ |
| **`ARCH-01`** | **P1** | Core/Scan | `android_core_dev` | **`ArchiveReconciliationEngine` 경로 정규화 및 ZIP 아카이브 아이템 중복 생성 방지**: 탐색 경로 canonicalPath distinct 처리 및 세션 방문 Set 추가 (`ArchiveReconciliationEngine.kt`) | **Done** ✅ |
| **`ARCH-02`** | **P1** | Core/DB | `android_core_dev` | **아카이브 삭제 시 `archive_items` 고아 레코드 누수 방지**: 외래키 CASCADE 적용 또는 삭제 트랜잭션에서 `deleteItemsByArchiveId` 병행 (`ArchiveDao.kt`, `ArchiveRepositoryImpl.kt`) | **Done** ✅ |
| **`ARCH-03`** | **P1** | Core/DB | `android_core_dev` | **`PhotoDao.unmarkArchivedByFileNames`에 `archive_id` 조건 추가**: 동명 사진 타 아카이브 오해제 버그 원천 차단 (`PhotoDao.kt`) | **Done** ✅ |
| **`ARCH-04`** | **P1** | Core/Engine | `android_core_dev` | **대용량 아카이브 병합(Merge) 전 디스크 잔여 용량(`freeSpace`) 사전 검증**: 디스크 용량 부족 시 조기 에러 반환 (`ZipArchiveEngine.kt`) | **Done** ✅ |
| **`DB-01`** | **P1** | Core/DB | `android_core_dev` | **`FolderDao`의 비인덱스 컬럼 `OR` 조인으로 인한 Full Table Scan 해소**: 인덱스 적용 및 쿼리 플랜 최적화 (`FolderDao.kt`) | **Done** ✅ |
| **`UI-01`**   | **P2** | UI/Compose | `android_ui_dev` | **`FolderOrganizerScreen` 하단 `ArchiveFloatingMiniBar` 중복 렌더링 제거**: `PocketShrinkNavHost` 전역 컴포넌트로 일원화 (`FolderOrganizerScreen.kt`) | **Done** ✅ |
| **`UI-02`**   | **P2** | UI/Compose | `android_ui_dev` | **`FolderDetailScreen` 미사용 `archiveProgressState` 파라미터 정리**: Dead parameter 제거 (`FolderDetailScreen.kt`) | **Done** ✅ |
| **`UX-01`**   | **P2** | UI/Archive | `android_ui_dev` | **백업 보관함 카드 클릭 시 뷰어 진입 불가 해결**: 카드 본체 탭 시 `ZipViewerScreen`으로 이동하고 복원 다이얼로그는 액션 버튼 클릭 시 노출 (`ArchiveListScreen.kt`) | **Done** ✅ |

---

### 23. Future Backlog (P2 Future Enhancements) 🚀

향후 고도화할 P2 태스크 목록입니다:

| Task ID | 우선순위 | 작업 항목 | 담당 에이전트 | 비고 |
| :--- | :---: | :--- | :--- | :--- |
| **`DES-106`** | **P2** | 용량 절감 통계 대시보드 인터랙션 디자인 및 축하 Lottie 애니메이션 에셋 | `ui_ux_designer` | 스프린트 3 착수 예정 |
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
