# ADR-0003: Antigravity Superpowers 프레임워크 도입 및 4인 멀티 에이전트 통합

- **작성일자**: 2026-09-30
- **작성자**: `scrum_secretary`, `android_core_dev`
- **상태**: 대체됨(Superseded) — ADR-0005

---

## 1. 맥락 및 배경 (Context)

- 본 안드로이드 프로젝트는 `ui_ux_designer`, `android_core_dev`, `android_ui_dev`, `scrum_secretary`의 4인 특화 멀티 에이전트 협업 체계로 개발을 진행 중입니다.
- 프로젝트 규모가 커지고 복잡한 비즈니스 로직(Room DB, MediaStore Scoped Storage, Zip 압축 엔진, MVI 상태 관리, Compose 애니메이션)이 증가함에 따라 다음 요구사항이 대두되었습니다:
  1. 기능 추가 전 체계적인 아이디어 구체화 및 명세화 표준 필요.
  2. 작업을 2~5분 단위의 bite-sized 태스크로 쪼개어 누락 없이 구현하는 계획 및 검증 자동화 필요.
  3. TDD(Test-Driven Development)의 엄격한 강제와 구현 완료 전 철저한 사전 검증(Verification Before Completion).
  4. Jetpack Compose 및 모바일 특화 UI/UX 엔지니어링 인텔리전스 결합.
- 이를 해결하기 위해 Google Antigravity 에이전트를 위한 상위 레벨 스킬/규칙 프레임워크인 **Antigravity Superpowers**(`bonnguyenitc/antigravity-superpowers`)를 도입하기로 결정하였습니다.

---

## 2. 결정 사항 (Decision)

1. **`.agent/` 인프라 구축 및 23개 Superpowers 스킬 배치**:
   - 프로젝트 루트에 `.agent/` 폴더를 생성하고 `rules/`, `skills/`, `workflows/`, `agents/` 구성을 배치.
   - `superpowers.md`를 `alwaysApply: true`로 설정하여 모든 에이전트 액션 전에 최적의 전문 스킬을 자동 참조하도록 강제.

2. **4인 멀티 에이전트와 Superpowers 스킬셋의 공식 결합**:
   - `scrum_secretary`: `brainstorming`, `writing-plans`, `executing-plans`, `subagent-driven-development`, `dispatching-parallel-agents`, `product-manager`
   - `ui_ux_designer`: `ux-designer`, `mobile-uiux-promax`, `frontend-design`, `brainstorming`
   - `android_core_dev`: `mobile-developer`, `test-driven-development` (TDD), `systematic-debugging`, `verification-before-completion`, `using-git-worktrees`
   - `android_ui_dev`: `mobile-developer`, `mobile-uiux-promax`, `test-driven-development`, `executing-plans`, `requesting-code-review`, `verification-before-completion`
   - `code-reviewer`: `requesting-code-review`, `receiving-code-review`, `verification-before-completion`

3. **Kotlin & Jetpack Compose 전용 코딩 스타일 규칙 채택**:
   - 기존의 웹 중심 코드 스타일을 폐기하고, 공식 Kotlin 코딩 컨벤션, Clean Architecture 계층 분리, Jetpack Compose Recomposition 최적화, MVI UDF 패턴을 강제하는 `code-styles.md` 수립.

4. **표준 워크플로우 파이프라인 가동**:
   - `Idea` → `/brainstorm` → `/write-plan` → `/execute-plan` → `/code-review` → `merge`

---

## 3. 대안 및 비교 (Alternatives Considered)

- **대안 A: 기본 AGENTS.md 프롬프트만 유지**:
  - 장점: 설정 추가 불필요.
  - 단점: 23개에 달하는 체계적 엔지니어링 스킬(TDD 절차, 4단계 디버깅, 모바일 UI 인텔리전스 등)의 부재로 인해 대규모 태스크 진행 시 품질 편차 및 누락 발생 위험.
- **대안 B: Antigravity Superpowers 프레임워크 전면 도입 (선택)**:
  - 장점: 입증된 스킬셋, 구조화된 워크플로우 커맨드, 모바일 특화 프롬프트 통합, 안드로이드 팀 에이전트와 완벽 결합.
  - 단점: 초기 세팅 필요 (금번 완료로 해소됨).

---

## 4. 파급 효과 및 결과 (Consequences)

### 긍정적 영향 (Pros)
- **높은 코드 품질 및 안정성**: TDD 및 사전 검증(Verification Before Completion) 스킬로 인해 결함이 조기에 차단됨.
- **예측 가능한 일정 관리**: 2~5분 단위의 세분화된 태스크 목록으로 작업 진척률을 실시간 추적 가능.
- **모바일 특화 UI 완성도 증대**: `mobile-uiux-promax` 스킬을 통해 Compose 인터랙션 및 접근성, MD3 스펙의 정밀 반영.
- **문서와 코드의 영속적 동기화**: 회의록(`docs/meetings/`), 백로그(`docs/backlog.md`), ADR(`docs/adr/`)이 에이전트 활동과 실시간 연동.

### 주의점 및 리스크 관리 (Risks & Mitigations)
- *규칙 준수에 따른 오버헤드*: 단순 질의나 1줄 수정의 경우 예외 조항(Trivial task exception)을 두어 불필요한 스킬 검색 오버헤드를 방지함.
