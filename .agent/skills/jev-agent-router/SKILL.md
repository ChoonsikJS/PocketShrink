---
name: jev-agent-router
description: >-
  Use TypeSafe AI Jev System One decision engine to read docs/backlog.md and triage
  which Android multi-agent (scrum_secretary, ui_ux_designer, android_core_dev, android_ui_dev, code-reviewer)
  must make technical, architectural, or design decisions.
---

# Jev AI Agent Router (TypeSafe AI)

## 개요
TypeSafe AI(typesafe.ai)의 **Jev**는 Non-Autoregressive 초고속 의사결정 모델(System One)입니다.
텍스트 생성 대신 **Choice(다중 선택), Score(점수 산정), Noul(확률 판별)**을 70~200ms 내에 병렬 수행합니다.

본 스킬은 복잡한 백로그(`docs/backlog.md`) 또는 새로운 요구사항이 들어왔을 때, 이를 분석하여 **어떤 에이전트의 결정이 필요한지** 객관적으로 판단하고 라우팅합니다.

## 도구 실행 방법

### 1. 백로그 전체 트리아지
```bash
node .agent/tools/jev-backlog-triage.mjs backlog
```
- 모든 미완료 태스크에 대해 담당 에이전트, 결정 유형, 복잡도(1~10), ADR 필요 여부를 출력합니다.

### 2. 신규 사용자 요구사항 실시간 라우팅
```bash
node .agent/tools/jev-backlog-triage.mjs query "요구사항 내용"
```

## 에이전트별 의사결정 기준표

| 판정 에이전트 | 결정 유형 (Decision Type) | 핵심 의사결정 대상 |
| :--- | :--- | :--- |
| **`scrum_secretary`** | `REQUIREMENT_ANALYSIS` | 요구사항 수렴, User Story 도출, 백로그 우선순위 및 스프린트 계획 |
| **`ui_ux_designer`** | `UI_UX_DESIGN_TOKEN` | MD3 테마 토큰, 화면 흐름(User Flow), 컴팩트 레이아웃, 에셋/아이콘 규격 |
| **`android_core_dev`** | `ARCHITECTURE_CORE` | Room DB 스키마, Scoped Storage 연동, Zip 무손실 압축, Clean Arch 계층 분리 |
| **`android_ui_dev`** | `COMPOSE_IMPLEMENTATION` | Jetpack Compose 화면 구현, MVI State/Event 바인딩, 컴포즈 애니메이션, @Preview |
| **`code-reviewer`** | `QUALITY_VERIFICATION` | 코드 품질 검증, SOLID 원칙, 런타임 크래시 및 adb 디스크 파일 무결성 감사 |
