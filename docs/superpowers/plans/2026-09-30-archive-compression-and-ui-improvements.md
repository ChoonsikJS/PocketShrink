# ZIP Archive 뷰어, 압축 엔진 수정 및 UI/UX 개편 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 사진 압축 실패 결함을 해결하고, ZIP 내부 사진 스트리밍 뷰어를 구현하며, 폴더 상세 화면 듀얼 액션 바 및 압축 시트/검색창 UI를 전면 개편합니다.

**Architecture:** 
1. Android Scoped Storage 호환성(`MANAGE_EXTERNAL_STORAGE` 및 App External Storage Fallback)을 확보하여 원자적 ZIP 압축 및 스마트 경량화(JPEG 품질 80% 압축) 파이프라인 완성.
2. `ZipArchiveEngine`에 `InputStream` 기반 비트맵 썸네일 디코딩 엔진을 구축하여 압축 파일 내 실시간 이미지 프리뷰 지원.
3. Jetpack Compose MVI 구조를 준수하여 `FolderDetailScreen`에 선택 모드 토글 및 듀얼 플로팅 바(삭제/압축) 추가, `ZipArchiveBottomSheet` 레이아웃 재배치 및 CTA 통합, `FolderOrganizerScreen` 상단 인라인 검색창 구현.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Zip4j, Android Room, Coil, MediaStore API.

---

## Tasks

### Task 1: Android 권한 및 압축 엔진 저장소 폴백 구현 (`android_core_dev`)
- [ ] `AndroidManifest.xml`에 `MANAGE_EXTERNAL_STORAGE` 추가
- [ ] `ZipArchiveEngineImpl.kt`에서 저장 디렉토리 쓰기 가능 여부 확인 및 `context.getExternalFilesDir("archives")` 안전 폴백 구현
- [ ] 스마트 경량화 모드에서 이미지 비트맵 리사이징/압축(JPEG 품질 80) 후 ZIP 엔트리로 저장하는 파이프라인 구현
- [ ] `ArchiveRepositoryImpl.kt`에서 압축 완료 후 `ArchiveEntity` 및 `ArchiveItemEntity` Room DB 저장 확실화
- [ ] 단위 테스트 실행으로 빌드 및 정상 동작 확인

### Task 2: ZIP 내부 압축 사진 실시간 비트맵 썸네일 뷰어 구현 (`android_core_dev` + `android_ui_dev`)
- [ ] `ZipArchiveEngine.kt`에 `getEntryThumbnailBitmap(archivePath, entryName, reqWidth, reqHeight): Bitmap?` 구현
- [ ] `ZipViewerViewModel.kt`에서 아카이브 로드 시 실물 엔트리 메타데이터 반영 및 비트맵 로딩 로직 연동
- [ ] `ZipViewerScreen.kt`의 회색 플레이스홀더를 실제 디코딩된 비트맵 이미지로 대체
- [ ] 개별 사진 클릭 시 고화질 확대 뷰어 다이얼로그(Full Preview Dialog) 추가

### Task 3: 정리함 폴더 상세열람 화면 '선택' 모드 및 하단 듀얼 액션 바 구현 (`android_ui_dev`)
- [ ] `FolderDetailViewModel.kt`에 `isSelectionMode` 상태 및 토글, `DeleteSelectedPhotos` 이벤트 추가
- [ ] `FolderDetailScreen.kt` 상단 TopAppBar 우측 액션을 '선택' 버튼으로 변경 (선택 모드 시 '취소' 및 '전체 선택')
- [ ] 사진 1장 이상 선택 시 하단에 슬라이드 업되는 듀얼 플로팅 바(`[ 🗑️ N장 삭제 ]`, `[ 📦 N장 압축 ]`) 구현
- [ ] 삭제 선택 시 안전 확인 다이얼로그 노출 후 `PhotoRepository` 삭제 연동

### Task 4: 인폴더 압축 바텀시트 레이아웃 재배치 및 CTA 통합 (`android_ui_dev`)
- [ ] `ZipArchiveBottomSheet.kt`에서 기존 독립형 "용량 절감 시뮬레이터" 카드 제거
- [ ] 레이아웃 순서 변경: (1) 아카이브 파일명 입력 -> (2) 압축 프리셋 선택 -> (3) 원본 사진 안전 휴지통 이동 스위치
- [ ] 하단 메인 CTA 버튼 문구를 `📦 압축 시 ${formatBytes(estimatedSavedBytes)} 절감하고 보관하기`로 결합

### Task 5: 정리함 탭 상단 인라인 검색창 확장 (Option A) 구현 (`android_ui_dev`)
- [ ] `FolderOrganizerScreen.kt`에서 본문의 기존 거대 검색창 제거
- [ ] TopAppBar 우측에 `[ 🔍 검색 아이콘 ]` 및 `[ 📁+ 새 폴더 아이콘 ]` 배치
- [ ] 검색 아이콘 클릭 시 TopAppBar가 인라인 `TextField`로 확장되어 실시간 검색어 입력 및 닫기('X') 지원

### Task 6: 전체 빌드 및 Pixel 7 Pro 에뮬레이터 검증 (`android_core_dev` + `android_ui_dev`)
- [ ] `./gradlew test assembleDebug` 실행 및 통과 검증
- [ ] 에뮬레이터 설치 후:
  - 사진 2장 선택 -> 삭제 및 압축 듀얼 바 확인
  - 압축 실행 -> `Pictures_archive_*.zip` 생성 성공 확인
  - 아카이브 열람 -> ZIP 내부 실제 사진 썸네일 노출 및 확대 확인
  - 정리함 상단 검색 아이콘 클릭 -> 인라인 검색창 확장 동작 확인
