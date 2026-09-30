# 📝 [회의록] 2026-09-30 긴급 개선 및 고급 폴더 관리 요구사항 분석

- **일시**: 2026-09-30 16:00 (KST)
- **참석자**: 사용자(Product Owner), `scrum_secretary`(서기/진행), `android_core_dev`(코어 아키텍처), `android_ui_dev`(UI/UX 구현), `code-reviewer`(품질 검증)
- **주제**: 압축 해제 시 ZIP 엔트리 제외, 새로고침 시 보관/삭제 상태 보존, 단일 탭 기본 뷰어(갤러리 모드), 폴더 롱터치 컨텍스트 메뉴(스와이프/삭제/압축/상세정보/이동) 분석 및 스프린트 계획 수립

---

## 🎯 1. 요구사항 및 문제 현상 분석 (Problem Statement)

### 1-1. Unzip 시 ZIP 안에서 사진이 제외되지 않는 현상
- **현상**: 인폴더 ZIP 아카이브에서 사진을 선택 복원(Selective Restore)하거나 전체 해제할 때, 디스크의 폴더에는 사진이 복원되지만 `.zip` 파일 내부에는 여전히 해당 사진 엔트리가 그대로 남아있어 용량 및 항목이 중복됨.
- **원인 분석**:
  - `ZipArchiveEngineImpl.restoreEntries()`가 `MediaStore` 및 파일 시스템에 압축을 풀어 기록만 하고, 원본 `.zip` 압축 파일에 대해 `zipFile.removeFile(entryName)`을 호출하지 않음.
  - `archive_items` 테이블 및 `archives` 테이블의 용량/사진수(`photoCount`) 갱신 또는 아카이브 소멸 처리가 누락됨.
- **해결 방안**:
  - `ZipArchiveEngine`: 선택 복원 완료 즉시 `zipFile.removeFile(entryName)`을 실행하여 아카이브 내에서 엔트리 실물 제거.
  - 잔여 엔트리가 0개가 되면 디스크의 `.zip` 파일 자체를 안전 삭제하고 DB의 `archives` 레코드도 완전 삭제.
  - 잔여 엔트리가 1개 이상이면 `archive.photoCount` 및 `archive.compressedSizeBytes`를 실측하여 Room DB에 반영.

---

### 1-2. 보관 및 삭제 후 수동 새로고침 시 수정한 내용이 초기화되는 현상
- **현상**: 스와이프 정리(메인 덱)에서 오른쪽(보관, Keep) 또는 왼쪽(삭제 대기, Trash)으로 넘긴 후, 상단의 새로고침(Refresh)을 누르면 방금 정리했던 사진들이 다시 덱의 맨 앞으로 전부 리로드되고 카운터가 0/N으로 초기화됨.
- **원인 분석**:
  - `SwipeViewModel.loadPhotos()`가 호출될 때 `syncMediaStore()`를 거치면서 `database.photoDao().insertPhotos()`가 `OnConflictStrategy.REPLACE`로 실행됨.
  - `MediaStoreScanner`가 반환하는 신규 `Photo` 객체들은 `is_trash_pending = 0`, `is_archived = 0` 기본값을 가지고 있어, 기존 DB에 기록되어 있던 상태를 `REPLACE`로 덮어써 초기화시킴.
  - 또한 '보관(Keep)' 액션의 영속적 플래그(`is_kept` 또는 `is_reviewed`)가 `PhotoEntity` 및 DB에 정의되어 있지 않아, 새로고침 시 아직 삭제 확정되지 않은 모든 사진이 다시 활성 쿼리(`getRecentActivePhotos`)에 걸려버림.
- **해결 방안**:
  - `PhotoEntity`에 `is_kept` (Boolean, default 0) 필드 추가 또는 보관 상태를 DB에 즉시 영속화.
  - `insertPhotos()` 시 기존 레코드의 상태(`is_trash_pending`, `is_kept`, `is_archived`)를 덮어쓰지 않고 보존하도록 Upsert 로직 보강.
  - `SwipeViewModel.loadPhotos()`에서 이미 보관되었거나(`is_kept == true`), 삭제 대기 중인(`is_trash_pending == true`) 사진은 활성 스와이프 덱에서 제외.
  - Undo 실행 시에만 `is_kept = false`, `is_trash_pending = false`로 롤백.

---

### 1-3. 인폴더 및 ZIP 아카이브 뷰어에서 '선택' 누르지 않고 사진 클릭 시 기본 뷰어(풀스크린) 노출
- **현상**:
  - 폴더 상세 화면(`FolderDetailScreen`): '선택' 모드가 아닐 때 사진을 터치해도 그냥 체크박스가 토글되어 직관적인 사진 감상이 불가능함.
  - ZIP 아카이브 뷰어(`ZipViewerScreen`): 사진을 터치하면 작은 다이얼로그 모달(단일 복원 안내 팝업)이 떠서 기본 갤러리처럼 크게 감상할 수 없음.
- **해결 방안**:
  - **선택 모드(`isSelectionMode == true`)**: 기존처럼 사진 터치 시 체크박스 토글 (다중 선택/압축/삭제용).
  - **일반 모드(`isSelectionMode == false`)**: 사진 터치 시 시스템 기본 갤러리 감성의 **풀스크린 포토 뷰어(FullScreenPhotoViewer)** 실행.
    - 순수 블랙 배경, `ContentScale.Fit` 비율의 대형 사진 렌더링.
    - 상단 뒤로가기 버튼, 파일명, 해상도, 용량, 촬영일자 정보 바 오버레이 (탭 시 표시/숨김).
    - ZIP 아카이브 내부 사진의 경우 무압축 스트리밍 고화질 비트맵을 풀스크린으로 디코딩하여 감상.

---

### 1-4. 정리함 폴더 롱터치(길게 누르기) 시 컨텍스트 바텀시트 메뉴 제공
- **요구 기능 목록**:
  1. ⚡ **스와이프 정리**: 선택한 해당 폴더 내의 사진들만 틴더식 스와이프 덱으로 불러와 집중 정리 (`{폴더명} 정리`).
  2. 🗑️ **삭제**: 폴더 내 사진 및 디렉토리 완전 삭제 (안전 확인 다이얼로그 포함).
  3. 📦 **압축**: 폴더 내 전체 사진을 한 번에 ZIP 파일로 압축하는 `ZipArchiveBottomSheet` 호출.
  4. ℹ️ **상세정보**: 폴더명, 디스크 물리 경로, 사진 수, 총 용량, 압축 아카이브 보유 여부 등을 표시하는 모달.
  5. 🚚 **이동**: 다른 대상 폴더를 선택한 후 다음 두 가지 선택지 분기 제공:
     - **선택지 A (폴더 째로 이동)**: 대상 폴더 내부에 현재 폴더를 서브폴더로 디렉토리 통째 이동 (`targetDir/currentFolderName/`).
     - **선택지 B (사진 전부 이동 후 폴더 삭제 - 병합)**: 현재 폴더 안의 모든 사진을 대상 폴더로 옮긴 뒤 기존 빈 폴더 완전 삭제.

---

### 1-5. 스와이프: 선택한 폴더 안에 있는 사진만 집중 정리
- **상세 명세**:
  - 네비게이션 라우트: `Screen.FolderSwipeCleanup("folder_swipe_cleanup/{bucketId}?folderName={folderName}")` 신설.
  - `SwipeViewModel` 확장: `bucketId` 인자가 전달되면 `photoRepository.getPhotosByBucketFlow(bucketId)`를 타겟팅하여 해당 폴더의 사진들로만 덱 구성.
  - 상단 타이틀: `"{folderName} 정리"` 표시.
  - 동작: 좌(삭제 대기), 우(보관), 상(다른 폴더 이동), Undo 바 완벽 호환.

---

## 📋 2. User Stories 및 인수 조건 (Acceptance Criteria)

### [Story 1] 아카이브 엔트리 제외 (Unzip Entry Exclusion)
> **As a** 기기 용량을 절약하고 사진을 선별 복원하는 사용자  
> **I want** ZIP 아카이브에서 사진을 풀면 해당 사진이 ZIP 파일 내부에서 삭제되기를 원한다  
> **So that** 복원된 사진이 ZIP 안에 중복 보관되어 용량을 낭비하지 않게 하기 위함이다.

- **Given**: 폴더 1에 1장의 사진이 압축된 `1_archive.zip`이 존재할 때
- **When**: 사용자가 해당 사진을 `[이 사진 원본 복원하기]` 또는 압축 해제할 때
- **Then**: 
  1. 사진 파일은 `/sdcard/Pictures/1`에 원본 복원된다.
  2. `1_archive.zip` 내부에서 해당 사진 파일 엔트리가 즉시 제거된다.
  3. ZIP 내 남은 사진이 0장이면 `1_archive.zip` 및 DB 아카이브 레코드가 완전히 삭제된다.

---

### [Story 2] 새로고침 시 스와이프 상태 영속 보존 (Persistent Deck State on Refresh)
> **As a** 대량의 사진을 스와이프로 정리 중인 사용자  
> **I want** 새로고침 버튼을 누르거나 미디어가 재색인되어도 보관(Keep)하거나 삭제(Trash)한 상태가 초기화되지 않기를 원한다  
> **So that** 이미 검토한 사진을 처음부터 다시 정리해야 하는 번거로움을 방지하기 위함이다.

- **Given**: 사용자가 10장의 사진 중 3장을 보관하고 2장을 삭제 대기함
- **When**: 상단 새로고침(Refresh) 버튼을 누를 때
- **Then**: 
  1. 보관된 3장과 삭제 대기 중인 2장은 덱에 다시 나타나지 않는다.
  2. 아직 정리하지 않은 나머지 5장부터 덱이 자연스럽게 유지된다.
  3. 전체 카운터 및 진행률이 유효하게 유지된다.

---

### [Story 3] 폴더/아카이브 기본 포토 뷰어 모드 (Default Photo Viewer)
> **As a** 폴더나 압축 아카이브 내부 사진을 구경하는 사용자  
> **I want** '선택' 모드가 아닐 때 사진을 터치하면 갤러리 앱처럼 전체 화면으로 시원하게 사진을 보고 싶다  
> **So that** 사진의 디테일을 선명하게 확인한 뒤 정리 여부를 결정하기 위함이다.

- **Given**: 폴더 상세 화면 또는 ZIP 아카이브 뷰어에 진입해 있고 상단 모드가 일반(선택 버튼 누르지 않음)일 때
- **When**: 그리드의 사진 썸네일을 터치할 때
- **Then**: 
  1. 풀스크린 포토 뷰어가 열리고 해당 사진이 대형 화면으로 고화질 렌더링된다.
  2. 상단 바에 파일명, 용량, 뒤로가기 버튼이 제공된다.
  3. 상단 '선택' 버튼을 누른 상태에서는 사진 터치 시 체크박스가 선택/해제된다.

---

### [Story 4] 정리함 폴더 길게 누르기 컨텍스트 메뉴 (Folder Long-Press Context Menu)
> **As a** 폴더 단위로 사진을 효율적으로 관리하고자 하는 사용자  
> **I want** 정리함에서 폴더를 길게 누르면 스와이프, 삭제, 압축, 상세정보, 이동 메뉴를 띄우고 싶다  
> **So that** 앨범 단위의 신속한 조작 및 정리를 한 곳에서 수행하기 위함이다.

- **Given**: 정리함 3열 그리드에 폴더들이 나열되어 있을 때
- **When**: 임의의 폴더 카드를 0.5초 이상 길게 누를(Long-press) 때
- **Then**: 
  1. 햅틱 피드백과 함께 바텀시트 메뉴가 열리며 [스와이프 정리, 폴더 삭제, 폴더 전체 압축, 폴더 상세정보, 폴더 이동] 항목이 노출된다.
  2. [스와이프 정리] 선택 시 해당 폴더 전용 스와이프 화면으로 즉각 이동한다.
  3. [폴더 이동] 선택 시 대상 폴더를 고른 후 '폴더 째로 이동'과 '사진 전부 이동 후 폴더 삭제' 중 선택할 수 있다.

---

## 🛠️ 3. 상세 스프린트 태스크 분해 (WBS & Agent Assignment)

| Task ID | 우선순위 | 작업 분류 | 담당 에이전트 | 상세 구현 내용 및 대상 파일 |
| :--- | :---: | :---: | :---: | :--- |
| **`CORE-301`** | **P0** | Core/Engine | `android_core_dev` | **Unzip 시 Zip 엔트리 실물 삭제 및 아카이브 갱신/소멸 파이프라인**<br>• `ZipArchiveEngineImpl.kt`: `zipFile.removeFile(entryName)` 호출, 남은 엔트리 0개 시 zip 파일 소각<br>• `ArchiveRepositoryImpl.kt`: 엔트리 삭제 후 `archive_items` 및 `archives` Room DB 동기화 |
| **`CORE-302`** | **P0** | Core/DB | `android_core_dev` | **보관(Keep) 상태 영속화 및 수동 새로고침 시 덮어쓰기 방지**<br>• `PhotoEntity.kt`: `is_kept` 컬럼 추가<br>• `PhotoDao.kt`: `updatePhotoKeptStatus()`, `getRecentActivePhotos()`에 `is_kept = 0` 조건 추가<br>• `PhotoRepositoryImpl.kt`: `syncMediaStore()` 시 기존 `is_kept`, `is_trash_pending` 보존 Upsert 구현 |
| **`CORE-303`** | **P0** | Core/Folder | `android_core_dev` | **폴더 삭제 및 2-Way 폴더 이동 파이프라인 구현**<br>• `PhotoRepositoryImpl.kt`: <br>  1) `deleteFolder(bucketId)`: 물리 디렉토리 및 내부 파일 일괄 삭제<br>  2) `moveFolderToParent(sourceBucketId, targetBucketId)`: 폴더 째로 하위 이동<br>  3) `mergeFolderPhotos(sourceBucketId, targetBucketId)`: 사진 전부 이동 후 원본 폴더 삭제 |
| **`UI-301`** | **P0** | UI/Viewer | `android_ui_dev` | **폴더 상세 및 ZIP 뷰어 풀스크린 포토 뷰어(FullScreenPhotoViewer) 구현**<br>• `FullScreenPhotoViewerDialog.kt` 신설: 다크 테마, 고화질 렌더링, 상단 파일 메타 오버레이<br>• `FolderDetailScreen.kt` & `ZipViewerScreen.kt`: 선택 모드 아닐 때 탭 시 풀스크린 뷰어 오픈, 선택 모드일 때만 체크박스 토글 |
| **`UI-302`** | **P0** | UI/Organizer | `android_ui_dev` | **정리함 폴더 길게 누르기(Long Click) 및 컨텍스트 바텀시트 구현**<br>• `FolderOrganizerScreen.kt`: `combinedClickable(onLongClick = ...)` 적용<br>• `FolderContextMenuBottomSheet.kt` 신설: 스와이프, 삭제, 압축, 상세정보, 이동 5개 메뉴 및 2-Way 이동 다이얼로그 |
| **`UI-303`** | **P0** | UI/Swipe | `android_ui_dev` | **폴더 전용 스와이프 정리 화면 연동**<br>• `PocketShrinkNavHost.kt`: `Screen.FolderSwipeCleanup` 라우트 등록<br>• `SwipeViewModel.kt`: 특정 `bucketId`가 주어질 경우 해당 폴더 사진만 로드 및 타이틀 `"{folderName} 정리"` 설정 |
| **`REV-301`** | **P0** | QA/Review | `code-reviewer` | **에뮬레이터 실기기 터치 & adb 디스크 파일 검증**<br>• Unzip 후 zip 내부 파일 제외 여부 `unzip -l` 확인<br>• 보관 후 새로고침 시 덱 유지 확인<br>• 기본 뷰어 풀스크린 표시 확인<br>• 롱클릭 5대 기능(스와이프/삭제/압축/상세/2-Way이동) 조작 캡처 증빙 |

---

## ⏱️ 4. 스프린트 실행 계획 순서

1. **Step 1 (Core)**: `CORE-301`, `CORE-302`, `CORE-303` 코어 엔진 및 데이터베이스 레이어 구현 (Unzip 엔트리 삭제, 보관 영속화, 2-Way 폴더 이동/삭제)
2. **Step 2 (UI)**: `UI-301`, `UI-302`, `UI-303` 풀스크린 기본 뷰어 컴포넌트, 폴더 롱클릭 바텀시트, 폴더 전용 스와이프 네비게이션 구현
3. **Step 3 (Build & Test)**: `./gradlew assembleDebug` 빌드 및 Pixel 7 Pro 에뮬레이터 설치
4. **Step 4 (Verification)**: 터미널 `unzip -l`, `ls -la`, 스크린샷 캡처 증빙을 통해 사장님 지시사항 5대 항목 전수 입증 보고

이상 서기(`scrum_secretary`)의 회의록 및 분석 보고를 마칩니다. 사장님(PO)의 승인을 거쳐 즉시 구현에 착수하겠습니다.
