# 📝 [2026-09-30] 사장님 지시사항 회의록: 실시간 파일 감지, 물리 파일/폴더 이동, 공개 저장소 구조 개편 및 3열 배치

- **일시**: 2026-09-30 13:25 (KST)
- **참석자**: 사장님, `scrum_secretary` (서기), `android_core_dev`, `android_ui_dev`, `ui_ux_designer`
- **회의 목적**: 실시간 파일 동기화, 실제 파일/폴더 시스템 반영, `root/pocketshrink` 공개 디렉토리 체계 구축 및 정리함 3열 UI 개편 요구사항 정리

---

## 1. 사장님 핵심 지시 안건 (Key Agenda)

1. **정리함 & 정리 탭 실시간 파일 반영 (No Manual Refresh)**
   - 수동 새로고침 버튼을 누르지 않아도 기기 및 앱 내 사진 변경 사항(추가/삭제/이동)이 실시간으로 읽혀 화면에 반영되어야 함.
2. **실제 물리 폴더 생성 및 물리 파일 이동 구현 (Real File System Move)**
   - 기존의 Room DB 가상 메타데이터만 변경되던 방식을 탈피하여, 실제로 기기 스토리지에 새 폴더 디렉토리가 생성되고 사진 원본 파일이 해당 폴더로 물리 이동되어야 함.
3. **사용자 접근 가능한 공개 저장소 경로 설정**
   - 현재 앱 내부 격리 저장소(`com.pocketshrink.app/files`)에 저장되던 압축 파일 및 결과물을 사용자가 기본 '내 파일(Files)' 앱에서 직접 열람/접근할 수 있는 공개 경로로 변경.
4. **정리함 그리드 레이아웃 3열(3 Columns) 개편**
   - 기존 2열 그리드에서 3열 그리드로 전환하여 한 화면에서 더 많은 폴더를 시원하게 탐색할 수 있도록 UI/UX 리팩토링.
5. **통일된 공개 루트 저장소 구조 (`root/pocketshrink/...`) 확립**
   - 모든 새 폴더, 정리된 폴더, 사진, 압축 파일의 기본 저장 경로를 `/storage/emulated/0/pocketshrink/`로 일원화.
   - **기본 규칙**: `root/pocketshrink/{폴더명}/` 안에 사진이 위치하며, 해당 폴더 안에서 압축이 실행되면 해당 폴더 내부에 `{폴더명}_archive.zip`이 인폴더(In-Folder) 생성됨.
   - (대안 대비): 시스템 충돌이나 필요 시 `root/pocketshrink/archive/` 분리 관리 가능성도 아키텍처에 포함.

---

## 2. 기술적 타당성 및 아키텍처 검토 (Technical Feasibility)

- **`MANAGE_EXTERNAL_STORAGE` 권한 활용**:
  - 앱의 `AndroidManifest.xml`에 이미 모든 파일 접근 권한(`MANAGE_EXTERNAL_STORAGE`)이 선언되어 있고 `MainActivity`에서 권한을 획득하도록 되어 있어, `/storage/emulated/0/pocketshrink/` 최상위 폴더 및 하위 디렉토리에 대한 자유로운 `File.mkdirs()`, `renameTo()`, `delete()` 물리 제어가 100% 가능함을 확인.
- **실시간 감지 (Real-time File Sync)**:
  - `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`에 대한 `ContentObserver` 등록을 통해 외부 또는 내부에서 사진 변경 발생 시 `StateFlow`로 즉각 자동 재스캔 트리거.
- **물리 파일 이동 및 MediaStore 재등록 파이프라인**:
  1. 원본 파일 존재 확인 및 대상 디렉토리(`pocketshrink/{폴더명}`) 생성
  2. 물리 파일 `renameTo` (파티션 간 이동 시 `copyTo` + `delete`)
  3. `MediaScannerConnection.scanFile()` 호출로 구 경로 해제 및 신규 경로 MediaStore 즉각 등록
  4. Room DB(`PhotoEntity`, `FolderEntity`) 동기화로 UI 즉각 반응

---

## 3. 핵심 결정 사항 (Key Decisions)

- [결정 1] **더미/샘플 데이터 완전 제거**: 빈 폴더 목록이나 아카이브에 더미 데이터를 띄우지 않고, 실제 `root/pocketshrink` 및 기기 스토리지 상태를 그대로 반영.
- [결정 2] **루트 디렉토리 표준화**: 기본 작업 경로를 `Environment.getExternalStorageDirectory()/pocketshrink` (`/storage/emulated/0/pocketshrink`)로 지정.
- [결정 3] **인폴더 압축(In-Folder Zip) 기본 채택**: 압축 대상 폴더 경로 내에 직접 `.zip` 생성하여 파일 관리 직관성 극대화.
- [결정 4] **3열 전용 반응형 카드 디자인**: 3열에 맞춰 카드 썸네일 비율, 폰트 크기, 패딩을 최적화하여 텍스트 잘림 방지.
- [결정 5] **Git 버전 관리 전담 위임**: 사장님 지시에 따라 서기(`scrum_secretary`)가 GitHub 공식 저장소(`ChoonsikJS/PocketShrink`)의 브랜치, 원자적 커밋, 원격 푸시 및 태그 관리 전권을 맡아 빈틈없이 운영함.

---

## 4. 에이전트별 액션 아이템 (Action Items)

| 우선순위 | 담당 에이전트 | 작업 내용 | 파일 범위 |
| :--- | :--- | :--- | :--- |
| **P0** | `scrum_secretary` | GitHub 공식 저장소(`ChoonsikJS/PocketShrink`) 형상/버전 관리 및 원격 동기화 | Git Repository |
| **P0** | `android_core_dev` | `root/pocketshrink` 파일/폴더 물리 생성 & 이동 로직 구현 | `PhotoRepositoryImpl.kt`, `FileStorageManager` |
| **P0** | `android_core_dev` | 인폴더 ZIP 압축 경로를 `pocketshrink/{폴더명}/`으로 수정 | `ZipArchiveEngine.kt`, `ArchiveRepositoryImpl.kt` |
| **P0** | `android_core_dev` | `MediaStoreObserver` 및 실시간 변경 감지 Flow 구현 | `MediaStoreScanner.kt`, `PhotoRepositoryImpl.kt` |
| **P0** | `android_ui_dev` | 정리함 그리드를 2열에서 3열(`GridCells.Fixed(3)`)로 변경 및 UI 최적화 | `FolderOrganizerScreen.kt` |
| **P1** | `android_ui_dev` | 새 폴더 생성 다이얼로그 확인 시 실제 물리 폴더 생성 UseCase/Event 연결 | `FolderOrganizerViewModel.kt`, `SwipeViewModel.kt` |
| **P1** | `ui_ux_designer` | 3열 그리드 카드 컴포넌트 여백 및 시인성 가이드라인 점검 | `FolderOrganizerScreen.kt` |
| **P0** | `scrum_secretary` | 백로그 갱신, 사장님 추가 지시사항 대기 및 스프린트 실행 계획 수립 | `docs/backlog.md` |

---

## 5. 다음 회의 및 계획 실행 준비
- 사장님께서 추가 지시사항을 말씀해주실 수 있도록 **퇴근 없이 24시간 항시 대기**.
- 추가 지시 완료 시 `/write-plan` 및 `/execute-plan`을 통해 즉각 개발자 투입 준비 완료.
