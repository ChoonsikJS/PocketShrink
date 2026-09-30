# 📐 Spec: ZIP Archive 뷰어, 압축 엔진 수정 및 UI/UX 개편

**작성일자**: 2026-09-30  
**작성자**: 4인 멀티 에이전트 팀 (`scrum_secretary`, `ui_ux_designer`, `android_core_dev`, `android_ui_dev`)  
**상태**: Approved by User (1-A, 2-A)

---

## 1. 개요 및 배경

사용자 테스트 중 발견된 핵심 결함 2건(압축 미작동, 압축 파일 내 사진 열람 불가)과 UI/UX 개선 요청 3건(선택 모드 듀얼 액션 바, 아카이브 생성 시트 재배치 및 CTA 통합, 정리함 상단 인라인 검색창)을 체계적으로 해결합니다.

---

## 2. 세부 요구사항 및 해결 방안

### ① 사진 압축 엔진 정상화 (기본 ZIP / 스마트 경량화)
- **문제 원인**: Android 11+ (API 30+) Scoped Storage 정책에 의해 외부 저장소(`/storage/emulated/0/Pictures/`)에 `java.io.File`로 직접 `.zip` 생성 시 `EACCES (Permission denied)` 발생.
- **해결 방안**:
  1. `AndroidManifest.xml`에 `MANAGE_EXTERNAL_STORAGE` 권한 추가.
  2. 디렉토리 쓰기 가능 여부(`canWrite()`) 체크 후, 쓰기 불가 시 `context.getExternalFilesDir("archives")`로 안전하게 폴백하여 100% 압축 성공 보장.
  3. **스마트 경량화**: 원본 이미지를 디코딩하여 EXIF 메타데이터를 보존하면서 품질 80% JPEG/WebP로 리사이징/압축 후 ZIP에 패키징하여 실질적인 대용량 절감 구현.
  4. 압축 성공 후 `ArchiveEntity` 및 `ArchiveItemEntity`를 Room에 저장하고, 원본 사진 안전 휴지통 이동 옵션 활성화 시 원본 사진을 Room/MediaStore에서 안전하게 삭제/이동 처리.

### ② ZIP Archive 내부 압축 사진 실시간 뷰어 구현
- **문제 원인**: 기존 `ZipThumbnailItem`이 엔진과 연결되지 않고 회색 플레이스홀더 아이콘으로만 렌더링됨.
- **해결 방안**:
  1. `ZipArchiveEngine`에 `getEntryThumbnailBitmap(archivePath, entryName, reqWidth, reqHeight)` 메서드 구현 (전체 압축 해제 없이 ZipEntry 스트림에서 `inSampleSize` 최적화 비트맵 추출).
  2. `ZipViewerScreen`의 각 썸네일에 실제 비트맵 렌더링.
  3. 개별 사진 탭 시 고화질 확대 뷰어 모달(Full Preview Dialog) 제공.

### ③ 정리함 폴더 상세열람 (`FolderDetailScreen`) 선택 모드 & 듀얼 액션 바 (1-A안)
- **상단 TopAppBar**:
  - 기본 상태: 우측 액션 버튼 **`선택`** 노출.
  - 선택 모드 활성화 상태: 우측 액션 버튼 **`취소`** 및 **`전체 선택`** 노출.
- **하단 플로팅 듀얼 액션 바**:
  - 1장 이상 선택 시 하단에 슬라이드 업 애니메이션으로 등장.
  - 좌측 버튼: `[ 🗑️ N장 삭제 ]` (VividCoral 배경 또는 아웃라인, 삭제 확인 다이얼로그 호출).
  - 우측 버튼: `[ 📦 N장 압축 ]` (DeepAmethyst 그라데이션, `ZipArchiveBottomSheet` 호출).

### ④ 인폴더 압축 바텀시트 레이아웃 재배치 및 CTA 통합
- **구성 요소 순서 개편**:
  1. 아카이브 파일명 입력 (`OutlinedTextField`)
  2. 압축 프리셋 선택 (`기본 ZIP` / `스마트 경량화 (추천)`)
  3. 원본 사진 안전 휴지통 이동 토글 (`Switch`)
- **용량 절감 시뮬레이터 바 제거 & 메인 CTA 버튼 결합**:
  - 기존 독립형 게이지/카드 제거.
  - 하단 CTA 버튼 텍스트: `📦 압축 시 ${formatBytes(estimatedSavedBytes)} 절감하고 보관하기`

### ⑤ 정리함 탭 상단 인라인 검색창 확장 (2-A안)
- 기존 본문의 거대한 검색창 영역 제거.
- 상단 TopAppBar 우측 액션에 `[ 🔍 검색 아이콘 ]` 및 `[ 📁+ 새 폴더 아이콘 ]` 나란히 배치.
- 검색 아이콘 클릭 시 TopAppBar가 인라인 `TextField`로 부드럽게 전환되며 실시간 폴더 필터링 지원 (닫기 버튼 제공).

---

## 3. 계층별 영향 파일

- **Core & Data**:
  - `app/src/main/AndroidManifest.xml`: `MANAGE_EXTERNAL_STORAGE` 추가
  - `app/src/main/java/com/pocketshrink/app/core/zip/ZipArchiveEngine.kt`: 폴백 저장소, 스마트 이미지 압축, 스트리밍 썸네일 디코더
  - `app/src/main/java/com/pocketshrink/app/data/repository/ArchiveRepositoryImpl.kt`: `ArchiveItem` DB 저장 및 스마트 압축 연동
- **Presentation & UI**:
  - `app/src/main/java/com/pocketshrink/app/feature/archive/ZipArchiveBottomSheet.kt`: 레이아웃 순서 변경 및 CTA 문구 통합
  - `app/src/main/java/com/pocketshrink/app/feature/archive/ZipViewerViewModel.kt` & `ZipViewerScreen.kt`: 실시간 비트맵 썸네일 렌더링 및 확대 프리뷰
  - `app/src/main/java/com/pocketshrink/app/feature/folder/FolderDetailScreen.kt` & `FolderDetailViewModel.kt`: "선택" 모드, 하단 듀얼 액션 바 (삭제 / 압축)
  - `app/src/main/java/com/pocketshrink/app/feature/folder/FolderOrganizerScreen.kt`: 상단 인라인 검색창 확장
