# 📝 [2026-09-30] 아카이빙 사진 임시 클립보드 복사 기능 회의록

- **일시**: 2026-09-30 17:40 (KST)
- **참석자**: 사용자(Product Owner), 서기(`scrum_secretary`), 코어 개발자(`android_core_dev`), UI 개발자(`android_ui_dev`), 코드 리뷰어(`code-reviewer`)
- **안건**: 아카이빙된 사진의 일시적 사용을 위한 "디바이스 클립보드 복사" 기능 분석 및 기술 스펙 확정

---

## 1. 논의 배경 및 요구사항 핵심

### 1-1. 문제 정의 (Problem Statement)
- 사용자가 기기 용량 확보를 위해 사진들을 ZIP 아카이브로 묶어두었으나, 메신저(카카오톡, 슬랙 등)로 특정 사진 1장을 전송하거나 메모장에 붙여넣고 싶을 때가 빈번하게 발생함.
- **기존 방식의 한계**:
  1. 아카이브 내 사진을 외부로 공유/사용하려면 **"원본 복원(Unzip)"**을 실행해야 함.
  2. 복원 시 갤러리(MediaStore)에 사진이 다시 영구 저장되어 절감했던 용량을 다시 소모함.
  3. 전송 후 다시 수동으로 삭제하거나 재압축해야 하는 극심한 사용자 피로도 발생.
  4. 특히 우리 앱의 Unzip 로직은 복원된 사진을 ZIP 엔트리에서 소각(`zipFile.removeFile()`)하므로 아카이브가 영구 변형/소실됨.

### 1-2. 요구사항 합의 및 가치 제안
- 원본 아카이브(`.zip`)는 일체 건드리지 않고(순수 읽기 전용), 원본 화질 그대로 임시 캐시(`cacheDir`)로 초고속 스트리밍 추출하여 **시스템 클립보드(`ClipboardManager`)에만 복사**함.
- 사용자는 원하는 앱(카톡, 노트 등)에서 즉시 **'붙여넣기(Paste)'**만 수행하고, 갤러리 오염이나 용량 낭비 없이 작업 종결.

---

## 2. 주요 기술적 결정사항 (Architecture Decision)

1. **무손실 캐시 스트리밍 (`cacheDir/clipboard/`)**:
   - 비트맵 재인코딩(손실 압축) 없이 ZIP 내부의 바이트 스트림을 파일 출력 스트림으로 직접 복사(`copyTo`)하여 100% 원본 해상도와 EXIF 보존.
2. **안드로이드 보안 및 권한 (`FileProvider`)**:
   - `androidx.core.content.FileProvider`를 등록하고 `ClipData.newUri`를 통해 시스템 클립보드에 전달.
   - OS가 붙여넣기 대상 앱에게 일시적 읽기 권한을 자동 상속(`grantUriPermissions="true"`).
3. **캐시 라이프사이클 관리**:
   - 임시 파일은 `context.cacheDir/clipboard/`에 타임스탬프 기반으로 생성되며, 복사 실행 시 24시간 초과 파일 자동 청소.

---

## 3. 세부 작업 분배 (Task Breakdown)

### ⚙️ 코어 개발실 (`android_core_dev`)
- **`CORE-401`**: `AndroidManifest.xml`, `res/xml/file_paths.xml` 내 `FileProvider` 선언 및 캐시 경로 설정
- **`CORE-402`**: `ZipArchiveEngineImpl`, `ArchiveRepositoryImpl` 내 `extractEntryToCache()` 무손실 스트리밍 구현
- **`CORE-403`**: `ClipboardHelper.kt` 구현 (FileProvider URI 발급, ClipData.newUri 시스템 클립보드 등록 및 구 캐시 파일 자동 삭제)

### 📱 UI 개발실 (`android_ui_dev`)
- **`UI-401`**: `FullScreenPhotoViewerDialog.kt` 상단 툴바에 [📋 클립보드 복사] 버튼 및 햅틱 피드백 추가
- **`UI-402`**: `ZipViewerScreen.kt`, `ZipViewerViewModel.kt` MVI 이벤트 연동 및 복사 완료 스낵바 노출
- **`UI-403`**: `ZipViewerScreen.kt` 선택 모드 하단 액션 바에 클립보드 복사 보조 버튼 배치

### 🔍 검증 (`code-reviewer`)
- **`REV-401`**: 실기기 및 에뮬레이터 환경에서 클립보드 복사 후 외부 앱(메모/카톡) 붙여넣기 정상 작동 및 ZIP 아카이브 원본 불변성 검증
