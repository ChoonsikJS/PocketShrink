# 🏛️ [ADR-002] Presentation 계층 MVI 패턴 및 StateFlow/SharedFlow 표준 채택

- **상태(Status)**: 승인됨 (Accepted)
- **일자(Date)**: 2026-09-29
- **결정자(Deciders)**: `scrum_secretary`, `android_core_dev`, `android_ui_dev`
- **기술 도메인**: Presentation Architecture, Unidirectional Data Flow (UDF), State Management

---

## 1. 배경 및 문제 상황 (Context)
- PocketShrink는 틴더식 스와이프 제스처, 인폴더 압축 프로그레스, 실시간 용량 계산, 다중 선택 및 드래그 앤 드롭 등 복잡한 비동기 인터랙션이 실시간으로 교차합니다.
- 여러 컴포넌트 간 상태 불일치, 사이드 이펙트 누수(예: 다이얼로그 중복 팝업, 내비게이션 중복 실행)를 방지하기 위해 엄격한 상태 관리 프레임워크가 요구되었습니다.

---

## 2. 고려된 대안 (Considered Options)

### 대안 A: 전통적인 MVVM (여러 개의 개별 LiveData/StateFlow)
- **장점**: 러닝 커브가 낮고 보일러플레이트가 적음.
- **단점**: 상태 변수가 여러 개로 분산되어 race condition 및 부분적 렌더링 결함 발생 위험.

### 대안 B: MVI (Model-View-Intent) + 단일 불변 UiState (선택됨)
- **장점**:
  - **단일 신뢰 원천(SSOT)**: 화면의 모든 상태를 1개의 불변 `UiState` 데이터 클래스로 캡슐화.
  - **단방향 데이터 흐름(UDF)**: UI 이벤트(`UiEvent`) -> ViewModel 리듀서 -> 새로운 `UiState` 방출의 예측 가능한 흐름.
  - **채널 기반 일회성 SideEffect 분리**: Navigation, Toast, Haptic, OS Trash IntentSender를 `SharedFlow`/`Channel`로 안전하게 전송.
  - 디버깅, 타임라인 로깅 및 테스트 용이성 극대화.
- **단점**: 초기 인터페이스 및 State/Event 보일러플레이트 작성 필요 (공통 `BaseViewModel`로 극복).

---

## 3. 결정 사항 (Decision)

1. 모든 화면(Screen)은 `BaseViewModel<S : UiState, E : UiEvent, SE : UiSideEffect>`를 상속하여 구현한다.
2. 상태 변경은 오직 ViewModel의 `setState { copy(...) }`를 통해서만 허용하며 불변성을 보장한다.
3. UI 계층은 `collectAsStateWithLifecycle()`을 사용하여 안드로이드 생명주기에 안전하게 상태를 수집한다.
4. 일회성 이벤트는 버퍼드 채널(`Channel<SE>(Channel.BUFFERED)`)을 통해 뷰의 재구독 시 중복 방출을 원천 차단한다.

---

## 4. 결과 및 영향 (Consequences)
- 60fps 스와이프 동작 중에도 상태 불일치(Inconsistent UI State) 제로 달성.
- UI 개발자(`android_ui_dev`)와 코어 개발자(`android_core_dev`) 간의 명확한 상태 계약(Contract) 확립.
