# 📱 Android Multi-Agent Project Team Guide (with Superpowers ⚡)

본 프로젝트는 안드로이드 앱 개발을 위한 특화된 4인의 멀티 에이전트 협업 체계와 **Antigravity Superpowers** 엔지니어링 프레임워크를 결합하여 운영됩니다.

---

## 👥 팀 구성 및 Superpowers 역할 매핑 (Team Roles & Superpowers)

| 에이전트 ID | 역할 (Role) | 핵심 담당 업무 | 보유 Superpower 스킬 | 대표 워크플로우 |
| :--- | :--- | :--- | :--- | :--- |
| **`scrum_secretary`** | **서기 & 회의록 분석<br>(스크럼 마스터)** | • 사용자 요구사항 실시간 분석 및 회의록 기록 (`docs/meetings/`)<br>• User Story 및 Given-When-Then 인수 조건 도출<br>• 백로그 관리 (`docs/backlog.md`) 및 작업 분해<br>• 팀 에이전트 간 태스크 분배 및 스프린트 진행 조율 | `brainstorming`<br>`writing-plans`<br>`executing-plans`<br>`subagent-driven-development`<br>`dispatching-parallel-agents`<br>`product-manager` | `/brainstorm`<br>`/write-plan`<br>`/execute-plan` |
| **`ui_ux_designer`** | **UI/UX 디자이너** | • Material Design 3 (Material You) 디자인 시스템 설계<br>• 사용자 경험 흐름(User Flow), 와이어프레임 작성<br>• Jetpack Compose 디자인 토큰(Color, Type, Shape, Dimens) 정의<br>• 접근성(a11y), 다크 테마 및 다양한 화면비 대응 가이드 | `ux-designer`<br>`mobile-uiux-promax`<br>`frontend-design`<br>`brainstorming` | `/mobile-uiux-promax`<br>`/brainstorm` |
| **`android_core_dev`** | **안드로이드 개발자 1<br>(코어/아키텍처, Pro 모델 ⚡)** | • Clean Architecture 및 MVI/MVVM 계층 구조 설계<br>• 로컬 DB(Room), 네트워크(Retrofit/Ktor), DataStore 구현<br>• 의존성 주입(Hilt/Koin), 비동기 처리(Coroutines/Flow)<br>• 도메인 모델, Repository, UseCases, TDD 단위 테스트 작성 | `mobile-developer`<br>`test-driven-development`<br>`systematic-debugging`<br>`verification-before-completion`<br>`using-git-worktrees` | `/debug`<br>`/code-review` |
| **`android_ui_dev`** | **안드로이드 개발자 2<br>(UI/피처/컴포즈)** | • 최신 Jetpack Compose 기반 화면 및 UI 컴포넌트 개발<br>• UI State & Event 바인딩, 컴포즈 애니메이션, 제스처 구현<br>• Navigation Compose (Type-Safe Nav) 화면 라우팅<br>• @Preview 작성, UI 단위/시나리오 테스트 및 사전 리뷰 | `mobile-developer`<br>`mobile-uiux-promax`<br>`test-driven-development`<br>`executing-plans`<br>`requesting-code-review`<br>`verification-before-completion` | `/execute-plan`<br>`/mobile-uiux-promax`<br>`/code-review` |
| **`code-reviewer`** | **코드 및 아키텍처 리뷰어** | • 완료된 작업의 계획 일치 여부(Plan Alignment) 검증<br>• 코드 품질, SOLID 원칙, 네이밍 및 테스트 커버리지 감사<br>• 심각도별(Critical / Important / Suggestion) 이슈 도출 | `requesting-code-review`<br>`receiving-code-review`<br>`verification-before-completion` | `/code-review` |

---

## 🔄 Superpowers 개발 사이클 (The Core Development Loop)

```mermaid
flowchart TD
    User["👤 사용자 (PO / Client)"]
    Secretary["📝 서기 & 회의록 분석 (scrum_secretary)"]
    Designer["🎨 UI/UX 디자이너 (ui_ux_designer)"]
    CoreDev["⚙️ 코어/아키텍처 개발자 (android_core_dev)"]
    UiDev["📱 UI/피처 개발자 (android_ui_dev)"]
    Reviewer["🔍 코드 리뷰어 (code-reviewer)"]

    User -->|"1. 요구사항 / 아이디어 제시"| Secretary
    Secretary -->|"2. /brainstorm (요구사항 명확화 & 회의록 docs/meetings/)"| Secretary
    
    Secretary -->|"3-A. UX/와이어프레임 설계 요청 (/mobile-uiux-promax)"| Designer
    Secretary -->|"3-B. /write-plan (2~5분 단위 작업 분해 & docs/backlog.md)"| Secretary

    Designer -->|"4. Compose 디자인 토큰 및 UI 명세 제공"| UiDev
    Secretary -->|"5-A. 도메인/데이터 계층 개발 위임 (TDD)"| CoreDev
    Secretary -->|"5-B. UI 컴포넌트 개발 위임 (/execute-plan)"| UiDev

    CoreDev -->|"6. UiState / ViewModel / Repository 연동"| UiDev
    UiDev -->|"7. 구현 완료 & 검증 (verification-before-completion)"| UiDev

    UiDev -->|"8. /code-review (계획 준수 및 품질 검증)"| Reviewer
    CoreDev -->|"8. /code-review (아키텍처 및 단위 테스트 검증)"| Reviewer

    Reviewer -->|"9. 리뷰 피드백 반영 및 백로그(Done) 갱신"| Secretary
    Secretary -->|"10. 스프린트 결과 보고"| User
```

---

## ⚡ 빠른 워크플로우 명령어 (Quick Workflows)

| 명령어 | 주 담당 에이전트 | 설명 |
| :--- | :--- | :--- |
| **`/brainstorm`** | `scrum_secretary` + `ui_ux_designer` | 새로운 기능/화면 추가 전 요구사항을 구체화하고 명세(Spec) 작성 및 회의록 저장 |
| **`/write-plan`** | `scrum_secretary` + `android_core_dev` | 승인된 명세를 2~5분 단위의 구체적인 태스크 목록으로 분해하고 `docs/backlog.md` 갱신 |
| **`/execute-plan`**| `android_core_dev` + `android_ui_dev` | 수립된 태스크를 단계별로 실행하고 체크포인트마다 검증 |
| **`/code-review`** | `code-reviewer` + `scrum_secretary` | 구현된 코드가 계획과 아키텍처 원칙에 부합하는지 정밀 점검 |
| **`/debug`** | `android_core_dev` | 크래시, ANR, 상태 불일치 버그를 4단계(원인분석-가설-재현-검증)로 체계적 해결 |
| **`/mobile-uiux-promax`** | `ui_ux_designer` + `android_ui_dev` | 안드로이드 MD3 및 Jetpack Compose에 최적화된 고품질 UI/UX 컴포넌트 설계 및 구현 |
| **`/jev-triage`** | `scrum_secretary` (Jev AI ⚡) | TypeSafe AI 'Jev' System One 의사결정 모델을 통해 백로그 분석 및 최적 에이전트 라우팅 (`node .agent/tools/jev-backlog-triage.mjs`) |
| **`"내가 테스트 해볼게"`** | `android_core_dev` + `android_ui_dev` | 🌟 **[사장님 특별 지시]** 최신 디버그 APK 빌드 후 PC 바탕화면(`PocketShrink_테스트.apk`)으로 즉시 내보내기 및 설치 안내 |
| **`"퇴근하기전에 깃에 올려놔"`** | `scrum_secretary` | 🌟 **[사장님 특별 지시]** 모든 작업 내역, 코드, 회의록, 백로그를 원자적 커밋 후 GitHub 원격 푸시 및 퇴근 일일 보고서 제출 |
| **`/update-superpowers`** | 자동 시스템 | Superpowers 스킬셋 및 패치 최신 버전 동기화 |

---

## 📁 프로젝트 구조 및 산출물 경로 (Documentation & Project Structure)

```
Iamside/
├── .agent/                    # Antigravity Superpowers 설정 디렉토리
│   ├── rules/                 # always-on 규칙 (superpowers.md, code-styles.md 등)
│   ├── skills/                # 23개 온디맨드 전문 스킬 (brainstorming, tdd, mobile 등)
│   ├── workflows/             # 워크플로우 정의 (/brainstorm, /write-plan, /execute-plan 등)
│   └── agents/                # 특화 서브에이전트 정의 (scrum_secretary, ui_ux, core, ui, reviewer)
├── AGENTS.md                  # 멀티 에이전트 시스템 및 팀 협업 가이드 (본 문서)
├── docs/
│   ├── meetings/              # 회의록 저장소 (YYYY-MM-DD-회의제목.md)
│   ├── design/                # UI/UX 디자인 가이드, 컬러/타이포 토큰, 화면 흐름도
│   ├── architecture/          # 안드로이드 아키텍처 및 모듈 구조 정의
│   ├── adr/                   # 아키텍처 결정 기록 (Architecture Decision Records)
│   └── backlog.md             # 프로젝트 요구사항 및 작업 현황 (To-Do / Doing / Done)
└── app/                       # Android 소스코드 (Jetpack Compose & Clean Architecture)
```

---

## 🛠️ 핵심 엔지니어링 표준 (Engineering Standards)

1. **테스트 주도 개발 (TDD)**: 구현 시 반드시 RED(실패 테스트) → GREEN(통과 코드) → REFACTOR 원칙을 준수합니다.
2. **사전 검증 (Verification Before Completion)**: 완료를 선언하기 전에 `./gradlew test` 또는 Compose `@Preview`를 통해 실제 동작을 입증해야 합니다.
3. **지속적 문서 동기화**: 모든 주요 요구사항 및 결정사항은 `scrum_secretary`를 통해 `docs/meetings/`와 `docs/backlog.md`에 실시간 반영됩니다.
4. **단방향 데이터 흐름 (UDF)**: UI는 불변의 `UiState`를 관찰하고, 이벤트는 상위(ViewModel)로 단방향 전달합니다.
5. **자율적 Jev AI 선제 트리아지 (Autonomous Jev Triage ⚡)**:
   - 사용자가 별도로 요청하지 않아도, 아래 상황에서는 효율성을 위해 에이전트가 선제적으로 Jev CLI 도구를 즉시 실행하여 객관적인 판정을 내립니다:
     - 💡 **새 요구사항 / 복합 기능 인입 시**: `node .agent/tools/jev-backlog-triage.mjs query "<요구사항>"` → 담당 에이전트, 결정 유형, 복잡도, ADR 필요 여부 즉시 판정
     - 📋 **스프린트 계획 수립 및 백로그 분해(`/write-plan`) 시**: `node .agent/tools/jev-backlog-triage.mjs backlog` → 미완료 태스크 일괄 트리아지 및 최적 에이전트 배정
     - 💥 **앱 크래시 로그 / Logcat 발생 시**: `node .agent/tools/jev-backlog-triage.mjs crash "<로그>"` → 70ms 만에 결함 영역(DB, Storage, UI 등) 및 심각도 선제 진단

