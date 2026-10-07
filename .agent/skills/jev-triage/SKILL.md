---
name: jev-triage
description: Read backlog and triage decisions to specific Android AI agents using TypeSafe AI Jev
---

# /jev-triage — Jev AI "System One" Backlog & Agent Triage

TypeSafe AI의 초고속 의사결정 모델인 **Jev**를 활용하여 프로젝트의 백로그(`docs/backlog.md`) 또는 사용자의 신규 요구사항을 분석하고, **어떤 AI 에이전트의 의사결정과 액션이 필요한지** 즉각 판정하여 라우팅합니다.

## 실행 절차

1. **Jev 백로그 트리아지 도구 실행**:
   ```bash
   node .agent/tools/jev-backlog-triage.mjs backlog
   ```
   - 전체 태스크를 파싱하여 진행 대기(Pending/Ready) 태스크를 추출합니다.
   - TypeSafe Jev API(`https://api.typesafe.ai/v1/systemone`) 또는 로컬 지능형 폴백 엔진으로 초고속 평가를 수행합니다.

2. **단일 요구사항 / 사용자 요청 실시간 판정 시**:
   ```bash
   node .agent/tools/jev-backlog-triage.mjs query "<사용자 요구사항 또는 질문>"
   ```

3. **💥 앱 크래시 로그 / Logcat 발생 시 초고속 1차 판정 (Crash Triage)**:
   ```bash
   node .agent/tools/jev-backlog-triage.mjs crash "<크래시 로그 또는 스택트레이스>"
   # 또는 파일로 전달
   node .agent/tools/jev-backlog-triage.mjs crash --file crash.log
   ```
   - 70ms 만에 결함 영역(ROOM_DB, SCOPED_STORAGE, COMPOSE_UI, ZIP_ENGINE 등), 담당 엔지니어, 심각도(1~10), Fatal 여부를 즉시 진단합니다.

4. **결과 분석 및 에이전트 위임**:
   - **`scrum_secretary`**: 요구사항 명세화(`docs/meetings/`), User Story 작성, 백로그 분해
   - **`ui_ux_designer`**: MD3 토큰 정의, 컴포즈 레이아웃 명세, 와이어프레임
   - **`android_core_dev`**: Clean Architecture, Room DB, Scoped Storage, TDD 코어 비즈니스 로직
   - **`android_ui_dev`**: Jetpack Compose UI 구현, MVI UiState/Event 바인딩, @Preview
   - **`code-reviewer`**: 품질 감사, 아키텍처 정합성, 실기기 런타임 검증

4. **백로그 동기화**:
   - `scrum_secretary`가 분석 결과를 `docs/backlog.md` 및 스프린트 계획에 실시간 반영합니다.
