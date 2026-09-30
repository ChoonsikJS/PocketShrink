# 🛠️ [2026-09-29] Android Studio Gradle Sync 오류 해결 보고서

- **일시**: 2026-09-29 17:47 (KST)
- **참석자**: 사용자, `android_core_dev`, `android_ui_dev`, `scrum_secretary`
- **안건**: Android Studio에서 환경 설정 중 발생한 Gradle sync failed 오류 원인 분석 및 해결

---

## 1. 근본 원인 분석 (Root Causes)

1. **Gradle Wrapper & AGP 비호환성**:
   - `gradle-wrapper.properties`에 지정된 `Gradle 9.7.1` 버전에서 AGP(Android Gradle Plugin 8.13.2)가 내부적으로 사용하는 `InternalProblems` API가 제거되어 동기화 오류 발생.
2. **`gradle.properties` 누락으로 인한 AndroidX 플래그 비활성화**:
   - `android.useAndroidX=true` 설정 파일이 누락되어 AAR 메타데이터 검증 단계(`checkDebugAarMetadata`)에서 빌드 중단.
3. **Android Studio 번들 JDK(Java 25)와 Kotlin 1.9.23 비호환성**:
   - 최신 Android Studio 2026.1에 번들된 `JetBrains Runtime (JBR 25.0.3)`의 자바 버전 문자열을 Kotlin 1.9.23의 구형 컴파일러가 인식하지 못하고 `IllegalArgumentException: 25.0.3` 예외 발생.
4. **Android 기본 런처 아이콘 에셋 누락**:
   - `AndroidManifest.xml`에서 참조하는 `@mipmap/ic_launcher`, `@mipmap/ic_launcher_round` 리소스가 누락되어 AAPT 링크 단계에서 에러 발생.
5. **컴포넌트 간 모델/타입 참조 불일치**:
   - `FolderDao.kt` 내 메서드 시그니처(`upsertFolders`, `updateCategoryTag`) 누락.
   - Compose 1.6의 `HapticFeedbackType` 미지원 상수(`SegmentTick`, `Success` 등) 사용.
   - 중복 선언된 MVI 계약(`SwipeUiState`, `UndoActionType`, `MviContract.kt`).

---

## 2. 조치 내역 (Fixes Applied)

1. **Gradle Wrapper 안정 버전 교정**:
   - `gradle-wrapper.properties`: `Gradle 9.3.0` (`https://services.gradle.org/distributions/gradle-9.3.0-bin.zip`)으로 조정.
2. **`gradle.properties` 신규 생성 및 설정**:
   - `android.useAndroidX=true`, `android.nonTransitiveRClass=true`, `org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8` 적용.
3. **Kotlin 2.0.21 및 KSP 2.0.21 최신화**:
   - `gradle/libs.versions.toml`: Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, `compose-compiler` 플러그인 연동. Java 25 환경 완벽 지원.
4. **기본 어댑티브 런처 아이콘 XML 생성**:
   - `res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml` 및 `res/mipmap-anydpi-v26/` 아이콘 리소스 생성.
5. **코드 참조 및 MVI Contract 통합**:
   - `FolderDao.kt`: `upsertFolders()`, `updateCategoryTag()` 정상 추가.
   - MVI Contract 단일화: `core.common.base.*` 패키지로 표준화 및 중복 파일 제거.
   - `HapticFeedbackType`: 표준 `TextHandleMove`, `LongPress`로 매핑 교정.

---

## 3. 최종 검증 결과
- `./gradlew.bat compileDebugKotlin`: **SUCCESS (0 Errors)**
- `./gradlew.bat assembleDebug`: **BUILD SUCCESSFUL in 2m 19s**
- 산출물: `app/build/outputs/apk/debug/app-debug.apk` (18.1 MB) 정상 생성 완료.
