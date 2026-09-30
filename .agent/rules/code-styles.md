---
description: Enforce Android Kotlin and Jetpack Compose code styles — agent MUST read and follow these rules before writing any code
alwaysApply: true
---

# Android & Jetpack Compose Code Styles

> **Core rule:** Kotlin official convention, Jetpack Compose best practices, Clean Architecture, 4-space indent, UDF (Unidirectional Data Flow) pattern.

<HARD-GATE>
Before writing, modifying, or generating ANY code, you MUST follow the Kotlin & Jetpack Compose rules defined below.
</HARD-GATE>

---

## 🏷️ Naming Conventions

- **Packages**: all lowercase without underscores (e.g., `com.iamside.feature.home`)
- **Classes / Interfaces / Sealed Interfaces**: `PascalCase` (e.g., `UserRepository`, `HomeUiState`)
- **Composable Functions**: `PascalCase` returning `Unit` (e.g., `HomeScreen`, `PrimaryButton`)
- **Regular Functions / Methods**: `camelCase` (e.g., `fetchUserData()`, `onItemClick()`)
- **Variables & Properties**: `camelCase` (e.g., `isRefreshing`, `userList`)
- **Constants**: `UPPER_SNAKE_CASE` (e.g., `DEFAULT_TIMEOUT_MS`)
- **MVI / UI States**:
  - State: `[Feature]UiState` (data class / sealed interface)
  - Event / Intent: `[Feature]UiEvent` (sealed interface)
  - Side Effect: `[Feature]UiEffect` (sealed interface)

---

## 📱 Jetpack Compose Guidelines

1. **Stateful vs Stateless Components**:
   - `[Feature]Screen`: ViewModel 주입받아 UiState 구독 및 Event 위임 처리 (Stateful)
   - `[Feature]Content`: 상태와 람다만 파라미터로 받는 순수 컴포저블 (Stateless, Preview & Test 용이)
2. **Modifier 파라미터 규칙**:
   - 재사용 컴포저블은 항상 `modifier: Modifier = Modifier`를 첫 번째 선택적 파라미터로 제공
   - 최상위 레이아웃에 해당 `modifier`를 체이닝 적용
3. **Recomposition 최적화**:
   - 데이터 홀더 클래스에 `@Immutable` 또는 `@Stable` 명시
   - 연산 비용이 크거나 의존성 있는 계산은 `remember(key) { ... }` 또는 `derivedStateOf` 사용
   - `LazyColumn` / `LazyRow`의 아이템은 고유 `key` 지정 필수
4. **Previews**:
   - 모든 화면 및 재사용 컴포넌트에 `@Preview(showBackground = true)` 필수 제공
   - 다크 모드 및 다양한 화면 크기(Phone/Tablet) 대응 프리뷰 작성

---

## 🏗️ Architecture & Asynchronous Patterns

1. **Clean Architecture 계층 분리**:
   - **Presentation**: UI Composable, ViewModel, UiState/UiEvent
   - **Domain**: 순수 Kotlin 비즈니스 모델, UseCase, Repository 인터페이스
   - **Data**: Entity, Room DAO, Retrofit API, Local/Remote Data Source, Repository 구현체
2. **Coroutines & Flow**:
   - UI 상태 노출은 `StateFlow` 사용 (`viewModelScope`에서 `stateIn()` 활용)
   - 1회성 이벤트(네비게이션, 스낵바 등)는 `Channel` 기반 `Flow` 또는 `SharedFlow` 활용
   - I/O 작업(DB, Network)은 명시적으로 `Dispatchers.IO` 컨텍스트 사용
3. **의존성 주입 (Hilt / Koin)**:
   - 생성자 주입(`@Inject constructor`) 기본 사용, 필드 주입 지양
4. **에러 핸들링**:
   - `runCatching` 및 `Result<T>` 또는 sealed class 기반 Result 패턴으로 안전한 에러 전파

---

## 🚫 Anti-Patterns (DO NOT)

- **UI 내부에서 비즈니스 로직 / DB / 네트워크 직접 호출 금지**
- **Composable 내부에서 CoroutineScope 무분별 생성 금지** (`LaunchedEffect` 또는 `rememberCoroutineScope` 사용)
- **ViewModel에 Context, View 참조 유지 금지** (메모리 누수 방지)
- **하드코딩된 색상 및 치수 지양** -> MaterialTheme 토큰 (`MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`) 사용
- **하드코딩된 문자열 지양** -> `stringResource(R.string.xxx)` 활용
