# 📋 [Design Spec] 사진 정리/정리함/아카이브 UI 및 기능 개선 명세서

- **작성일**: 2026-09-30
- **상태**: 승인 완료 (User Approved)
- **대상**: PocketShrink (Iamside) 안드로이드 앱

---

## 1. 개요 및 변경 목적

사용자 검토를 통해 확인된 미구현 기능 및 UI 미흡 사항 8가지를 체계적으로 해결합니다:
1. **메인 화면의 새 폴더 생성 및 이동 기능 구현**
2. **하단 3단 네비게이션 재편성**: `[정리함]` - `[전체 정리]` - `[스크린샷]` (B안 채택)
3. **정리함 탭 명칭 및 박스 아이콘 적용**: `Icons.Filled.Inventory2` (이모지 배제, MD3 Box Icon)
4. **'스마트 앨범 보관함' 명칭을 '정리함'으로 통합 변경**
5. **폴더 상세 열람 화면(`FolderDetailScreen`) 구현 및 아카이브/사진 연동**
6. **ZIP 아카이브 컴포넌트를 바(Bar) 형태로 전면 개편**: 절감률 게이지 강조형(B안), 📦 박스 이모지만 유지하고 📸/💾/🎉 등 제거
7. **새로운 사진 실시간 로드 및 MediaStore 스캐너 결함 개선**: `DATE_ADDED` 폴백, 한글 "스크린샷" 파일명 대응, 권한 승인 즉시 동기화 파이프라인
8. **스크린샷 정리 탭의 새로고침(`Refresh`) 액션 탑재**: 뒤로가기 대신 동기화 새로고침 아이콘 배치

---

## 2. 세부 설계 (Detailed Design)

### 2.1 하단 네비게이션 구조 (Navigation)
- **탭 순서 (User Selected B안)**:
  1. `정리함` (`Screen.FolderOrganizer`): 라우트 `folder_organizer`, 아이콘 `Icons.Filled.Inventory2` / `Icons.Outlined.Inventory2`
  2. `전체 정리` (`Screen.SwipeAllPhotos`): 라우트 `swipe_all`, 아이콘 `Icons.Filled.Style` / `Icons.Outlined.Style`, 전체 활성 사진 스와이프
  3. `스크린샷` (`Screen.SwipeScreenshots`): 라우트 `swipe_screenshots`, 아이콘 `Icons.Filled.Screenshot` / `Icons.Outlined.Screenshot`, 스크린샷 전용 스와이프
- **추가 라우트**:
  - `folder_detail/{bucketId}?folderName={folderName}`: 폴더 상세 열람 화면
  - `zip_viewer/{archiveId}`: 인폴더 ZIP 아카이브 내부 뷰어

### 2.2 ZIP 아카이브 바(Bar) 형태 UI (User Selected B안)
- **컴포넌트**: `ZipArchiveBar.kt`
- **레이아웃 명세**:
  - 컨테이너: 높이 ~80dp, `ArchiveCardShape (16dp)`, 표면 `surfaceVariant`
  - 상단: `📦 ${archive.fileName}` (15sp, Bold) + 우측 `${archive.formattedRatioPercentage} 절감` 뱃지 (CleanMint)
  - 중앙: 높이 5dp의 수평 그라디언트 프로그레스 게이지 바 (`DeepAmethyst` -> `CleanMint`)
  - 하단: 좌측 `${archive.itemCount}장 보관` + 우측 `${compressedSize} (원본 ${originalSize})`
  - **이모지 규칙**: 📦 박스 이모지 외 모든 이모지(📸, 💾, 🎉) 삭제 준수

### 2.3 폴더 상세 열람 화면 (`FolderDetailScreen`)
- **컴포넌트**: `FolderDetailScreen.kt`, `FolderDetailViewModel.kt`
- **구조**:
  - **TopAppBar**: 뒤로가기 버튼, 폴더 이름, 사진 장수, `📦 선택 압축` 버튼
  - **아카이브 섹션**: 해당 폴더 내 생성된 ZIP 파일이 존재할 경우 `ZipArchiveBar` 목록 렌더링 (클릭 시 `ZipViewer`로 이동)
  - **사진 그리드 섹션**: 3~4열 격자 레이아웃, 다중 선택 모드, 썸네일 고화질 비동기 로딩
  - **압축 연동**: 사진 선택 후 `선택 압축` 탭 시 `ZipArchiveBottomSheet` 호출

### 2.4 새 폴더 생성 및 이동 (QuickFolderAssign)
- **시나리오**:
  1. 스와이프 덱에서 위로 스와이프(또는 폴더 버튼 탭) 시 `QuickFolderAssignSheet` 오픈
  2. 하단 `+ 새 폴더 만들어 이동` 버튼 클릭 시 `NewFolderDialog` 표시
  3. 폴더명 입력 후 확인 시 DB에 신규 폴더 추가 및 현재 사진의 `bucketId`/`bucketName` 업데이트
  4. 시트 닫힘 및 하단 Undo 플로팅 바 노출 (`"사진 1장을 '{folderName}' 폴더로 이동함"`)

### 2.5 새로운 사진 스캔 & 새로고침 파이프라인
- **`MediaStoreScanner.kt` 개선**:
  - `DATE_TAKEN`이 0인 경우 `DATE_ADDED * 1000L`을 날짜로 대체
  - 스크린샷 판별 로직에 한국어 `"스크린샷"` 키워드 추가
- **권한 승인 시점 동기화**:
  - `MainActivity`에서 `RequestMultiplePermissions` 콜백 시 즉시 `photoRepository.syncMediaStore()` 트리거
- **수동 새로고침**:
  - 스크린샷 탭 TopAppBar에 `Icons.Default.Refresh` 배치
  - 탭 시 로딩 스피너 및 최신 미디어 재스캔 실행

---

## 3. 구현 단위 및 영향 파일

| 계층 | 파일 경로 | 변경 내용 |
| :--- | :--- | :--- |
| **Nav** | `navigation/PocketShrinkNavHost.kt` | 3단 탭 순서(B안), 박스 아이콘, `FolderDetail` 라우트 등록 |
| **Feature (Folder)** | `feature/folder/FolderOrganizerScreen.kt` | "정리함" 명칭 변경, 폴더 클릭 시 `FolderDetail` 네비게이션 연동 |
| **Feature (Folder)** | `feature/folder/FolderDetailScreen.kt` | 폴더 상세 열람 신규 화면 (ZIP 바 + 사진 그리드 + 선택 압축) |
| **Feature (Folder)** | `feature/folder/FolderDetailViewModel.kt` | 폴더별 사진/아카이브 로드 및 선택 상태 관리 MVI ViewModel |
| **Feature (Folder)** | `feature/folder/QuickFolderAssignSheet.kt` | 새 폴더 생성 다이얼로그 호출 및 콜백 연동 |
| **Feature (Archive)**| `feature/archive/ZipArchiveBar.kt` | B안 게이지형 바 컴포넌트 신규 구현 (불필요 이모지 제거) |
| **Feature (Swipe)**  | `feature/swipe/SwipeCleanupScreen.kt` | 모드별(전체/스크린샷) 타이틀, 새로고침 아이콘, 새 폴더 다이얼로그 연동 |
| **Feature (Swipe)**  | `feature/swipe/SwipeViewModel.kt` | `refreshPhotos()`, `createNewFolderAndAssign()`, 모드 분리 |
| **Data/Scanner**     | `data/mediastore/MediaStoreScanner.kt` | `DATE_ADDED` 폴백, 한글 "스크린샷" 검출 보강 |
| **App**              | `MainActivity.kt` | 권한 획득 시 즉시 자동 동기화 호출 |
