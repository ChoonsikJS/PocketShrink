# 📐 Design Spec: Sprint 1.6 Tesla Style & Archive Backup Rework

## 1. Overview
사용자의 12가지 이슈 및 디자인 피드백을 반영하여 안드로이드 사진 정리 앱 PocketShrink의 안정성과 UI/UX를 최고 수준으로 고도화합니다.

## 2. Core Architecture Changes

### 2.1 Photo Query Fixes
- `PhotoDao.kt`:
  - `getRecentActivePhotosByBucket(bucketId: String, folderName: String?, limit: Int)`:
    - 쿼리에서 `is_kept = 0` 조건 제거. 사용자가 명시적으로 폴더 정리를 실행할 때 기존 보관 여부와 무관하게 해당 폴더 내 활성 사진을 보여주어야 함.
    - `WHERE (bucket_id = :bucketId OR bucket_name = :folderName) AND is_trash_pending = 0 AND is_archived = 0`
- `SwipeViewModel.kt`:
  - `setFolderCleanupMode(bucketId: String, bucketName: String)` 호출 시 `currentBucketId`와 `currentBucketName`을 모두 보존하고 `loadPhotos()`에서 해당 폴더의 활성 사진을 로드.
  - `pendingKeptIds`는 현재 세션 중에 우측 스와이프한 사진만 제외하도록 처리.

### 2.2 Archive Auto-Backup on Folder Deletion
- 경로: `/sdcard/pocketshrink/backup_archive/`
- 폴더 삭제 (`deleteFolder`) 시:
  1. 대상 폴더 내 `.zip` 파일 스캔.
  2. 아카이브 파일이 존재할 경우 `/sdcard/pocketshrink/backup_archive/` 디렉토리를 생성하고 파일 이동.
  3. DB의 `archives` 테이블에서 `bucket_id = "backup_archive"`, `archive_path = destPath` 업데이트.
  4. 폴더 삭제 완료 후 안내 텍스트 반환:
     `"폴더 내 ${archiveNames.joinToString(", ")} 이 자동으로 백업 되었습니다. 여전히 pocketshrink는 소중한 사진을 간직하고 있어요."`
- 백업 아카이브 복원:
  - 기존 원본 폴더로 복원 vs 새 앨범(폴더명 사용자 입력) 생성 후 복원 분기 제공.

### 2.3 0 Photo Handling & Empty Folder Prompt
- 스와이프 정리 진입 시 대상 사진이 0장인 경우:
  - 일반 카테고리(최근/월별): "정리할 사진이 없습니다." 안내 스낵바/알림.
  - 폴더/앨범: "이 폴더에는 사진이 없습니다. 폴더를 삭제하시겠습니까?" 다이얼로그 표출.
  - 삭제 승인 시 2.2의 아카이브 백업 파이프라인 수행 후 폴더 삭제.

## 3. UI/UX & Design Token Changes

### 3.1 Tesla Minimalist Dark Palette
- `Theme.kt` & `Color.kt`:
  - `Background`: `#000000` (Pitch Black)
  - `Surface`: `#0A0A0C`
  - `SurfaceVariant`: `#141416`
  - `SurfaceContainerHighest`: `#1E1E22`
  - `Outline`: `#27272A`
  - `OnSurface`: `#F4F4F5`
  - `OnSurfaceVariant`: `#8E8E93`
  - 포인트 컬러 보존: `CleanMint` (보관/체크), `VividCoral` (삭제), `DeepAmethyst` (메인/브랜드)

### 3.2 Compact Minimalist Height & Spacing
- `TopAppBar`: 컴팩트 높이 적용 (약 48dp), 패딩 최소화.
- `NavigationBar`: 슬림 패딩 적용, 텍스트 및 아이콘 정렬 간소화.

### 3.3 Archive Screen Navigation
- 압축 보관함 바 탭 시 `Screen.ArchiveList` 라우트로 우측 슬라이드 화면 전환.
- 상단 헤더: `압축 보관함`
- 서브텍스트: `총 N개 · OOO KB 절감` (작은 회색 캡션 스타일).

### 3.4 Swipe Cleanup Refinement
- 상단 바:
  - 새로고침 아이콘 제거 (정리하기 Hub 탭에만 유지).
  - 중앙에 카테고리명 (예: `Camera`, `2026년 9월`, `스크린샷`, `최근 사진`) 배치.
  - 카테고리 하단에 `현재/전체` (예: `1/8`) 작은 회색 캡션 표시.
- 하단 액션 버튼 순서:
  1. `[🗑️ 삭제]` (Swipe Left)
  2. `[↺ Undo]` (실행 취소)
  3. `[📁 폴더이동]` (Swipe Up)
  4. `[💚 보관]` (Swipe Right)

### 3.5 Album Tab & Empty Folder Icon
- 하단 2번째 탭 명칭: `정리함` / `앨범` ➡️ `Album`
- 빈 폴더(`coverPhotoUri == null`) 썸네일: 기존 폴더 아이콘 대신 슬림한 회색 `✕` 표시.
