# ADR-0005: Antigravity `.agent/` 체계 폐기 및 Claude Code 전환

- **작성일자**: 2026-10-26
- **작성자**: Claude Code
- **상태**: 채택됨(Accepted) — ADR-0003을 대체하고, ADR-0004의 에이전트 라우팅 부분을 대체

---

## 1. 맥락 및 배경 (Context)
- 개발 도구를 Antigravity에서 Claude Code로 바꾼다. Claude Code는 `.agent/`(rules, skills, agents)와 `AGENTS.md`를 읽지 않고 `CLAUDE.md`를 읽는다.
- `.agent/`에는 360개 파일이 있었다. 5개 역할 에이전트, 8개 규칙, 37개 스킬, 디자인 데이터 사본 3벌이다. 대부분 아래 중 하나에 해당했다.
  - Antigravity 전용: `run_command` 행 방지, `.agent/rules` 길이 제한, `auto_commit` 게이트
  - Claude Code 내장 기능이나 플러그인과 중복: superpowers 스킬 세트, `code-reviewer`, `/code-review`, 디버깅·TDD 스킬
  - 이 앱과 무관: 웹 프론트엔드, Stripe 결제, npm publish, Oxlint
  - 이미 고장: `mobile-uiux-promax`는 존재하지 않는 `.agent/workflows/`를 참조
- 역할 에이전트 4개(`scrum_secretary`, `ui_ux_designer`, `android_core_dev`, `android_ui_dev`)는 Claude Code에서는 메인 세션이 그대로 하는 일이라 위임의 이득이 없다.

## 2. 결정 사항 (Decision)
1. `.agent/`와 `AGENTS.md`를 삭제한다. 커스텀 서브에이전트는 두지 않는다(0개).
2. 실제로 쓰이던 프로젝트 규칙만 루트 `CLAUDE.md`로 옮긴다.
   - 버그 수정 전 원인 분석 보고 후 승인
   - 요청 시에만 커밋·푸시
   - "내가 테스트 해볼게", "퇴근하기전에 깃에 올려놔" 지시
   - docs 경로
   - Android 코드 규칙(계층, MVI `BaseViewModel`, Compose, Hilt)
3. Jev 트리아지 도구는 `scripts/jev-backlog-triage.mjs`로 옮긴다. 라우팅할 에이전트가 없어졌으므로 `assigned_agent` 질문을 제거한다. 일회성 명령 `today`, `adaptive`와 Jev를 쓰지 않는 `diff` 명령도 제거한다.
4. 일반 스킬이 필요하면 vendoring하지 않고 Claude Code 플러그인으로 설치한다(예: superpowers, typesafe).

## 3. 대안 및 비교 (Alternatives Considered)
- **대안 A: `.agent/agents/*`를 `.claude/agents/`로 1:1 변환**
  - 장점: 기존 팀 구조를 유지한다.
  - 단점: 역할극 오버헤드가 생긴다. 내장 리뷰와 중복된다.
- **대안 B: 스킬을 `.claude/skills/`로 이전**
  - 장점: 오프라인에서도 쓸 수 있다.
  - 단점: 업스트림과 버전이 어긋나고 유지보수 부담이 생긴다.
- **대안 C: 전부 폐기하고 `CLAUDE.md` 단일화 (선택)**
  - 장점: 규칙이 한 곳에 모이고 관리할 파일이 최소가 된다.

## 4. 파급 효과 및 결과 (Consequences)
- **긍정적 영향 (Pros)**: 규칙의 출처가 하나가 된다. 저장소에서 360개 파일이 줄어든다. 고장 나거나 무관한 지침이 에이전트 행동에 섞이지 않는다.
- **부정적 영향 또는 트레이드오프 (Cons / Risks)**:
  - Antigravity로는 더 이상 같은 규칙으로 작업할 수 없다.
  - 과거 회의록·백로그·플랜 문서에 남은 에이전트 이름과 `.agent/` 경로는 이력으로 그대로 둔다.
