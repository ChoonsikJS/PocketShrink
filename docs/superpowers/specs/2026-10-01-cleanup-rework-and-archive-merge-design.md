# 📐 Spec: 전체 정리 메인 허브 리워크, 핀치 줌, 앨범 롱터치 및 아카이브 병합

**작성일자**: 2026-10-01  
**작성자**: 4인 멀티 에이전트 팀 (`scrum_secretary`, `ui_ux_designer`, `android_core_dev`, `android_ui_dev`)  
**상태**: Approved by PO (사장님 지시사항)

---

## 1. 개요 및 배경

기존 "바로 스와이프 정리" 단일 진입 방식에서 벗어나, 사용자가 사진을 목적별(**최근 사진 / 월별 사진 / 앨범 / 기타 폴더**)로 선택하여 집중 정리할 수 있는 **메인 정리 허브(Hub)** 체계로 전면 리워크합니다.  
또한 스와이프 중 사진 세부 확인을 위한 **핀치 줌(Pinch-to-zoom)**, 앨범 내 신속 다중 선택을 위한 **롱터치 선택 모드 전환**, 그리고 동일 폴더 내 추가 압축 시 기존 아카이브가 덮어써져 사진이 유실되던 치명적 결함을 **아카이브 병합(Merge) / 신규 분기(Numbered)** 로직으로 완벽하게 해결합니다.

---

## 2. 세부 컴포넌트 및 인터랙션 설계

### ① 메인 정리 허브 (`CleanupHubScreen.kt`)
* **상단 헤더**:
  * 타이틀: `정리하기` (H1 Bold, Material Theme)
  * 우측 액션: 새로고침(`Refresh`) 아이콘 및 전체 사진 통계 뱃지
* **상단 4개 서브 탭 (TabRow / ScrollableTabRow)**:
  1. **`최근 사진`**:
     * 최근 7일/30일 내 사진 장수 및 용량 요약 카드
     * 대표 썸네일 가로 캐러셀 또는 미니 그리드 미리보기
     * 메인 CTA: `⚡ 최근 사진 N장 정리 시작` ➡️ 스와이프 화면 진입
  2. **`월별 사진`**:
     * 연도-월별(예: 2026년 9월, 2026년 8월, ...) 카드 리스트
     * 각 카드: 월 명칭, 사진 장수, 총 용량, 대표 썸네일, `[정리하기]` 버튼
     * 특정 월 [정리하기] 클릭 시 해당 월 사진들만 필터링된 스와이프 덱 진입
  3. **`앨범`**:
     * 기본 사진첩(Camera, Screenshots, Pictures 등) 카드 그리드
     * 카드 클릭 시 해당 앨범 전용 스와이프 덱 진입
  4. **`기타 폴더`**:
     * 외부 생성 폴더(1, 2, 3, 4, 5, Download 등) 카드 그리드
     * 카드 클릭 시 해당 폴더 전용 스와이프 덱 진입

### ② 하단 네비게이션 바 개편 (`PocketShrinkNavHost.kt`)
* 3개 메인 탭:
  1. `[정리하기]` (신규 `CleanupHubScreen`, 아이콘: `Icons.Filled.CleaningServices` 또는 `AutoAwesome`)
  2. `[앨범]` (기존 3열 그리드 `FolderOrganizerScreen`, 아이콘: `Icons.Filled.PhotoLibrary`)
  3. `[스크린샷 정리]` (기존 스크린샷 전용 스와이프 덱, 아이콘: `Icons.Filled.Smartphone`)

### ③ 스와이프 카드 탭 시 전체화면 & 핀치 줌 (`FullScreenPhotoViewerDialog.kt`)
* **인터랙션**:
  * 스와이프 카드 터치 시 `FullScreenPhotoViewerDialog` 풀스크린 팝업 노출.
  * `Modifier.graphicsLayer`와 `detectTransformGestures` 연동:
    * `scale`: `1.0f` ~ `4.0f` (핀치 제스처 시 부드러운 스케일링)
    * `offset`: 확대 상태(`scale > 1.0f`)에서 두 손가락 드래그(Pan)로 화면 경계 내 자유로운 이동
    * 더블 탭: 1.0x ↔ 2.0x 고속 줌 토글

### ④ 앨범 폴더 상세 사진 롱터치 선택 (`FolderDetailScreen.kt`)
* `FolderDetailScreen` 내 각 사진 아이템에 `.combinedClickable` 적용:
  * **일반 탭(Click)**:
    * `isSelectionMode == false`: 풀스크린 뷰어 오픈
    * `isSelectionMode == true`: 체크박스 선택/해제 토글
  * **롱터치(Long Click)**:
    * `isSelectionMode == false`: 햅틱 진동과 함께 즉시 `isSelectionMode = true` 전환 및 해당 사진 선택 처리!

### ⑤ 🌟 동일 폴더 내 아카이브 추가 압축 시 병합 vs 분기
* **원인**: 기존 로직은 같은 파일명(`{folder}_archive.zip`)을 지정하면 `ZipFile`이 기존 파일을 덮어써서 기존에 압축되어 있던 사진 엔트리가 물리적으로 소각되었음.
* **해결 파이프라인**:
  1. 사용자가 폴더에서 사진들을 선택하고 [📦 압축]을 누르면, 대상 디렉토리에 동일한 파일명의 `.zip`이 이미 존재하는지 사전 검사.
  2. **기존 아카이브 존재 시 선택 UI 노출**:
     * **`[기존 아카이브에 병합]` (추천)**:
       * `ZipArchiveEngine.compressPhotosToArchive()`에서 `ZipFile`을 생성하여 기존 `.zip` 파일에 `zipFile.addFiles(...)` 또는 `zipFile.addStream(...)`으로 새 사진들을 추가.
       * 기존 엔트리는 100% 보존되며 새 사진 엔트리가 아카이브 내에 함께 저장됨.
       * Room DB: 기존 `ArchiveEntity`의 `photoCount = 기존 + 추가`, `compressedSizeBytes = 실측치`로 업데이트하고, `ArchiveItemEntity`에 신규 사진들 추가 삽입.
     * **`[새 아카이브로 생성]`**:
       * 기존 파일명 뒤에 자동으로 인덱스를 붙여 `아카이브명 (2).zip`을 기본값으로 추천하여 충돌 방지.

---

## 3. 계층별 수정 및 생성 대상 파일

- **Core & Data**:
  - `app/src/main/java/com/pocketshrink/app/core/zip/ZipArchiveEngine.kt`: 아카이브 병합(Merge) 및 안전 추가 로직, 고유 파일명 자동 생성 유틸
  - `app/src/main/java/com/pocketshrink/app/data/repository/ArchiveRepositoryImpl.kt`: 아카이브 병합 트랜잭션 및 Room DB 갱신
  - `app/src/main/java/com/pocketshrink/app/data/local/dao/PhotoDao.kt`: 월별 사진 조회 및 날짜 기반 통계 쿼리
  - `app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt`: 월별/카테고리별 사진 로드 UseCase 지원
- **UI & Presentation**:
  - `app/src/main/java/com/pocketshrink/app/feature/hub/CleanupHubScreen.kt` *(신규)*: 메인 4탭(최근/월별/앨범/기타) 허브 프로토타입
  - `app/src/main/java/com/pocketshrink/app/feature/hub/CleanupHubViewModel.kt` *(신규)*: 허브 데이터 및 스와이프 라우팅 관리
  - `app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCardDeck.kt`: 카드 탭 시 전체화면 호출 콜백 연동
  - `app/src/main/java/com/pocketshrink/app/feature/common/FullScreenPhotoViewerDialog.kt`: 핀치 줌(Pinch-to-zoom) 및 드래그 팬 제스처 적용
  - `app/src/main/java/com/pocketshrink/app/feature/folder/FolderDetailScreen.kt`: 사진 롱터치 시 선택 모드 자동 전환
  - `app/src/main/java/com/pocketshrink/app/feature/archive/ZipArchiveBottomSheet.kt`: 기존 아카이브 감지 시 병합/분기 선택 UI 제공
  - `app/src/main/java/com/pocketshrink/app/navigation/PocketShrinkNavHost.kt`: 하단 탭 명칭(`정리하기`, `앨범`, `스크린샷 정리`) 및 라우팅 갱신
