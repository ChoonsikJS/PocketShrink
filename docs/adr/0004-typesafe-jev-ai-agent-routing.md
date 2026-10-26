# ADR-0004: TypeSafe Jev AI 기반 백로그 트리아지 및 에이전트 라우팅 도구 채택

- **작성일자**: 2026-10-02
- **작성자**: `scrum_secretary`, `android_core_dev`
- **상태**: 채택됨(Accepted) — 에이전트 라우팅 및 도구 경로는 ADR-0005로 대체 (`scripts/jev-backlog-triage.mjs`)

---

## 1. 맥락 및 배경 (Context)

- 본 안드로이드 프로젝트는 4인 멀티 에이전트 체계(`scrum_secretary`, `ui_ux_designer`, `android_core_dev`, `android_ui_dev`)와 코드 리뷰어(`code-reviewer`)가 협업하여 방대한 스프린트와 백로그를 소화하고 있습니다.
- 백로그(`docs/backlog.md`)에 수많은 기능, 리팩터링, 버그 수정 과제가 쌓이면서 신규 요구사항 발생 시:
  1. 어떤 에이전트의 기술적 의사결정과 액션이 필요한지,
  2. 해당 결정의 유형(요구사항 분석, UI/UX 명세, 코어 아키텍처, Compose UI, 품질 검증)이 무엇인지,
  3. 작업 복잡도와 ADR 수립 필요성이 얼마나 되는지
  를 신속하고 객관적으로 판단할 수 있는 전문 도구의 필요성이 대두되었습니다.
- TypeSafe AI(https://typesafe.ai/)에서 출시한 **Jev**는 Non-Autoregressive 초고속 구조화 의사결정 모델(System One)로서, 기존 생성형 LLM 대비 최대 200배 빠르고(70~200ms) Choice, Score, Noul 판단에 최적화되어 있습니다.

---

## 2. 결정 사항 (Decision)

1. **Jev AI를 에이전트 전용 의사결정/트리아지 도구로 채택**:
   - 앱 런타임 소스코드가 아닌, Antigravity 개발 환경의 `.agent/tools/jev-backlog-triage.mjs` 독립 실행형 도구로 연동.
   - 백로그(`docs/backlog.md`)를 자동 스캔하여 미완료 태스크별 최적 에이전트 및 결정 항목을 즉각 분류.

2. **Jev 3대 프리미티브 활용 규격**:
   - **`assigned_agent` (Choice)**: `scrum_secretary` / `ui_ux_designer` / `android_core_dev` / `android_ui_dev` / `code-reviewer`
   - **`decision_type` (Choice)**: `REQUIREMENT_ANALYSIS` / `UI_UX_DESIGN_TOKEN` / `ARCHITECTURE_CORE` / `COMPOSE_IMPLEMENTATION` / `QUALITY_VERIFICATION`
   - **`complexity_score` (Score 1~10)**: 기술적 복잡도
   - **`needs_adr` (Noul 0.0~1.0)**: 중대 아키텍처 결정 필요 확률

3. **장애 격리 및 지능형 로컬 폴백**:
   - API 키가 없거나 네트워크 통신 불가 시에도 프로젝트 키워드 분석에 기반한 지능형 로컬 휴리스틱 엔진이 가동되어 100% 가동성을 보장.

4. **워크플로우 통합**:
   - `/jev-triage` 워크플로우 및 `.agent/skills/jev-agent-router/` 스킬 등록.

---

## 3. 대안 및 비교 (Alternatives Considered)

- **대안 A: 일반 생성형 LLM(GPT/Claude) 프롬프트 질의 방식**:
  - 장점: 유연한 긴 설명 가능.
  - 단점: 수십 개 백로그 태스크 분석 시 수십 초 이상의 레이턴시 발생 및 토큰 낭비, 비결정론적 출력 포맷.
- **대안 B: TypeSafe Jev AI "System One" 도구 연동 (선택)**:
  - 장점: 70~200ms의 즉각적인 응답, 정형화된 Typed 결과(Choice, Score, Noul), 에이전트 팀 워크플로우에 즉시 기계적 바인딩 가능.

---

## 4. 파급 효과 및 결과 (Consequences)

### 긍정적 영향 (Pros)
- **명확한 R&R 배분**: 애매한 태스크나 복합 이슈 발생 시 어떤 에이전트가 주도해야 하는지 즉시 객관적 결론 도출.
- **빠른 스프린트 플래닝**: 백로그 내 미완료 작업의 복잡도와 ADR 필요 여부를 1초 내에 파악하여 스프린트 계획 수립 시간 단축.
- **개발 환경 경량성 유지**: Android 앱 소스코드(`app/`)에 불필요한 서드파티 라이브러리 추가 없이 에이전트 계층에서 깔끔하게 운영.
