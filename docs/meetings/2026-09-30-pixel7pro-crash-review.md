# 🛠️ [2026-09-30] Google Pixel 7 Pro 실행 즉시 종료(Shutdown/Crash) 해결 보고서

- **일시**: 2026-09-30 09:35 (KST)
- **참석자**: 사용자, `code-reviewer`, `android_core_dev`, `android_ui_dev`, `scrum_secretary`
- **안건**: `/code-review` - Android Studio에서 Google Pixel 7 Pro 가상 기기(AVD) 프리뷰 및 앱 실행 시 즉시 종료(Shutdown)되는 현상 정밀 분석 및 해결

---

## 1. 근본 원인 분석 (Root Causes)

실시간 ADB Logcat 및 Android Studio `idea.log`를 정밀 추적한 결과, **두 가지 독립적인 결함**이 복합적으로 작용하여 앱 및 에뮬레이터 강제 종료를 유발했습니다.

### ① 앱 즉시 크래시: `Fatal SecurityException` (Coil 이미지 로더 미인가 인터넷 접근)
- **원인 분석**:
  - `SwipeViewModel.kt` 및 `FolderOrganizerViewModel.kt`에서 로컬 미디어가 없을 때의 샘플 폴백 데이터로 `https://picsum.photos/...` 원격 URL을 사용하도록 설정되어 있었습니다.
  - Jetpack Compose 화면(`SwipeCardDeck.kt`, `FolderOrganizerScreen.kt`)에서 Coil의 `AsyncImage`가 해당 URL을 로딩하기 위해 OkHttp 네트워크 요청을 시도했습니다.
  - 그러나 [AndroidManifest.xml](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/AndroidManifest.xml)에 `android.permission.INTERNET` 권한이 선언되어 있지 않았습니다.
  - Android OS 커널이 `android_getaddrinfo` 시스템 콜을 `EPERM (Operation not permitted)`으로 즉각 차단하였고, OkHttp의 `DnsSystem.lookup`이 비검사 예외(`java.lang.SecurityException: Permission denied (missing INTERNET permission?)`)를 백그라운드 스레드(`OkHttp Dispatcher`)에 발생시켜 앱 프로세스가 실행 0.1초 만에 `FATAL EXCEPTION`으로 비정상 종료되었습니다.

### ② 에뮬레이터 자체 셧다운: `bad color buffer handle 22` (OpenGL 렌더러 버그)
- **원인 분석**:
  - 사용자 환경의 Google Pixel 7 Pro 가상 기기(`Pixel_7_Pro.avd`)는 Android 15/16 프리뷰 계열의 최신 16KB 페이지 지원 시스템 이미지(`system-images\android-37.2\google_apis_playstore_ps16k\x86_64\`)를 탑재하고 있었습니다.
  - AVD 설정의 `hw.gpu.mode=auto`가 내부 소프트웨어 렌더러(`opengl32sw.dll`) 탐색에 실패한 후 호스트 ANGLE로 전환되었으나, `Guest Angle is still unstable for API > 35` 경고와 함께 `bad color buffer handle 22` 에뮬레이터 크래시가 발생했습니다.
  - 또한 이전의 비정상 종료 스냅샷(`fastboot.forceFastBoot=yes`)이 반복 로딩되면서 에뮬레이터 코어 프로세스가 20초 카운트다운 후 자체 Graceful Shutdown을 유발하고 있었습니다.

---

## 2. 해결 및 조치 내역 (Fixes Applied)

### 1) AndroidManifest 권한 보강
- [AndroidManifest.xml](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/AndroidManifest.xml)에 인터넷 및 네트워크 상태 조회 권한을 추가하여 Coil의 비동기 DNS/HTTP 룩업 시 발생하는 `SecurityException`을 원천 차단했습니다.
  ```xml
  <uses-permission android:name="android.permission.INTERNET" />
  <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
  ```

### 2) Room DB & 로컬 미디어 연동 강화 (불필요한 외부 통신 배제)
- [PhotoDao.kt](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/java/com/pocketshrink/app/data/local/dao/PhotoDao.kt), [PhotoRepository.kt](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/java/com/pocketshrink/app/domain/repository/PhotoRepository.kt), [PhotoRepositoryImpl.kt](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt)에 `getRecentActivePhotos(limit)` 메서드를 구현.
- [SwipeViewModel.kt](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeViewModel.kt)가 앱 구동 시 기기 내부의 실제 사진(스크린샷 및 최근 활성 사진)을 우선 조회하도록 파이프라인을 개선. 기기에 사진이 전혀 없을 때에만 안전한 기본 카드를 노출하도록 방어 로직 적용.

### 3) Compose 아이콘 Deprecation 교정
- [SwipeCleanupScreen.kt](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/java/com/pocketshrink/app/feature/swipe/SwipeCleanupScreen.kt) 및 [UndoPillBar.kt](file:///C:/Users/SSAFY/Desktop/GBB/Iamside/app/src/main/java/com/pocketshrink/app/feature/swipe/UndoPillBar.kt)에서 더 이상 지원되지 않는 `Icons.Default.Undo`를 최신 권장 규격인 `Icons.AutoMirrored.Filled.Undo`로 교체.

### 4) Pixel 7 Pro 가상 기기(AVD) 하드웨어 가속 최적화
- `C:\Users\SSAFY\.android\avd\Pixel_7_Pro.avd\config.ini` 설정을 최적화:
  - `hw.gpu.mode = host`: 호스트 PC의 고성능 GPU(NVIDIA GeForce RTX 5060 Ti) 직접 가속으로 전환하여 ANGLE 버퍼 크래시 해결.
  - `hw.ramSize = 4096`: 16KB 페이지 사이즈 시스템 이미지에 걸맞게 RAM을 2GB → 4GB로 증설.
  - `fastboot.forceColdBoot = yes`, `fastboot.forceFastBoot = no`: 손상된 캐시 스냅샷 복원을 차단하고 항상 무결한 콜드 부팅 보장.

---

## 3. 검증 결과 (Verification Results)

1. **Gradle 빌드 및 단위 테스트**:
   - `./gradlew test`: **BUILD SUCCESSFUL in 22s** (모든 빌드 및 컴파일 무결점 통과)
2. **Pixel 7 Pro AVD 실제 구동 상태**:
   - `adb shell dumpsys window`: `mCurrentFocus=Window{... com.pocketshrink.app/com.pocketshrink.app.MainActivity}` 유지 확인
   - `adb logcat | Select-String "FATAL EXCEPTION"`: **0건 (Crash 완전 소멸)**
3. **핵심 화면 렌더링 및 네비게이션**:
   - `SwipeCleanupScreen`: 틴더식 카드 덱 고화질 렌더링 및 60fps 인터랙션 확인
   - `FolderOrganizerScreen`: 검색바, 카테고리 칩 필터, 2x2 ZIP 아카이브 카드 렌더링 확인
   - `ZipViewerScreen`: ZIP 내부 무압축 스트리밍 그리드 및 1-Tap 무손실 복원 UI 정상 확인
