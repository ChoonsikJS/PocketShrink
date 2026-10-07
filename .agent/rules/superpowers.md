---
description: Superpowers workflow rules - apply when building features, debugging, or planning any development task
alwaysApply: true
---

# Superpowers Skills & Multi-Agent Team Integration

> **Core rule:** Before any implementation/debugging/planning action, check if a skill applies and read its `SKILL.md`. Skip only for trivial factual questions with zero implementation.

This workspace uses the **Superpowers** skills library located in `.agent/skills/` and integrates with our 4-agent Android development team.

## 👥 Android Team & Superpowers Skill Mapping

| Agent ID | Role | Integrated Superpowers Skills | Core Workflows |
|---|---|---|---|
| **`scrum_secretary`** | 서기 & 회의록 분석 / 스크럼 마스터 | `brainstorming`, `writing-plans`, `executing-plans`, `subagent-driven-development`, `dispatching-parallel-agents`, `product-manager` | `/brainstorm`, `/write-plan`, `/execute-plan` |
| **`ui_ux_designer`** | UI/UX 디자이너 | `ux-designer`, `mobile-uiux-promax`, `frontend-design`, `brainstorming` | `/mobile-uiux-promax`, `/brainstorm` |
| **`android_core_dev`** | 코어/아키텍처 개발자 | `mobile-developer`, `test-driven-development` (TDD), `systematic-debugging`, `verification-before-completion`, `using-git-worktrees` | `/debug`, `/code-review` |
| **`android_ui_dev`** | UI/피처/컴포즈 개발자 | `mobile-developer`, `mobile-uiux-promax`, `test-driven-development`, `executing-plans`, `requesting-code-review`, `verification-before-completion` | `/execute-plan`, `/mobile-uiux-promax`, `/code-review` |
| **`code-reviewer`** | 코드 및 아키텍처 리뷰어 | `receiving-code-review`, `requesting-code-review`, `verification-before-completion` | `/code-review` |

---

## ⚡ Core Rule: Check Skills Before Acting & Autonomous Jev Decision

**Before any response or action**, check if a relevant skill applies. If there's even a 1% chance a skill applies, read it via `view_file` on its `SKILL.md` and follow it exactly.

**⚡ Autonomous Jev Decision Trigger (No explicit prompt needed)**:
Even if the user does NOT explicitly ask for `/jev-triage`, automatically execute Jev System One CLI (`node .agent/tools/jev-backlog-triage.mjs`) in the following high-efficiency scenarios:
1. **New Complex Requirement / Feature Idea**: Run `node .agent/tools/jev-backlog-triage.mjs query "<requirement>"` to instantly obtain optimal agent assignment, decision type, complexity (1~10), and ADR necessity.
2. **Backlog Breakdown & Sprint Planning (`/write-plan`)**: Run `node .agent/tools/jev-backlog-triage.mjs backlog` to batch-triage pending tasks to suitable team agents.
3. **App Crash / Stacktrace Log**: Run `node .agent/tools/jev-backlog-triage.mjs crash "<log>"` to triage the fault domain, severity, and fatality in 70ms before starting `/debug`.

**Exception:** Skip the skill check for trivial tasks — simple factual questions, one-line answers, or requests that clearly involve zero implementation. If in doubt, check anyway.

---

## 📚 Available Superpowers Skills

### 🔄 Development Workflow
| Skill | Path | When to Use |
|---|---|---|
| `jev-triage` / `jev-agent-router` | `.agent/skills/jev-triage/SKILL.md` | Autonomous backlog triage, query routing, and crash domain diagnosis via Jev System One |
| `brainstorming` | `.agent/skills/brainstorming/SKILL.md` | Before ANY creative work — adding features, building components, modifying behavior |
| `writing-plans` | `.agent/skills/writing-plans/SKILL.md` | After design is approved — break work into 2-5 min tasks |
| `executing-plans` | `.agent/skills/executing-plans/SKILL.md` | When running a plan in batches with human checkpoints |
| `subagent-driven-development` | `.agent/skills/subagent-driven-development/SKILL.md` | When dispatching subagents per task with two-stage review |
| `test-driven-development` | `.agent/skills/test-driven-development/SKILL.md` | During ALL implementation — RED → GREEN → REFACTOR |
| `systematic-debugging` | `.agent/skills/systematic-debugging/SKILL.md` | When debugging any issue (Crash, ANR, Logic bug) |
| `verification-before-completion` | `.agent/skills/verification-before-completion/SKILL.md` | Before declaring any fix or task is done |
| `requesting-code-review` | `.agent/skills/requesting-code-review/SKILL.md` | Before submitting code for review |
| `receiving-code-review` | `.agent/skills/receiving-code-review/SKILL.md` | When responding to review feedback |
| `using-git-worktrees` | `.agent/skills/using-git-worktrees/SKILL.md` | When starting work on a new isolated branch |
| `finishing-a-development-branch` | `.agent/skills/finishing-a-development-branch/SKILL.md` | When tasks complete — merge / PR / discard |
| `dispatching-parallel-agents` | `.agent/skills/dispatching-parallel-agents/SKILL.md` | When running concurrent subagent workflows |
| `writing-skills` | `.agent/skills/writing-skills/SKILL.md` | When creating new skills |
| `using-superpowers` | `.agent/skills/using-superpowers/SKILL.md` | When starting any conversation — find and use skills |

### 📱 Android & Technical Skills
| Skill | Path | When to Use |
|---|---|---|
| `mobile-developer` | `.agent/skills/mobile-developer/SKILL.md` | Android Kotlin, Jetpack Compose, Coroutines, Room, Retrofit |
| `mobile-uiux-promax` | `.agent/skills/mobile-uiux-promax/SKILL.md` | Android MD3, dynamic color, touch targets, gestures, responsiveness |
| `frontend-design` | `.agent/skills/frontend-design/SKILL.md` | Visual hierarchy, spacing, typography, aesthetic polish |
| `frontend-developer` | `.agent/skills/frontend-developer/SKILL.md` | Web/Multiplatform UI components |

### 🎯 Product & Design
| Skill | Path | When to Use |
|---|---|---|
| `product-manager` | `.agent/skills/product-manager/SKILL.md` | Product requirements, feature prioritization, backlog |
| `ux-designer` | `.agent/skills/ux-designer/SKILL.md` | User flows, wireframes, information architecture |
| `copywriter` | `.agent/skills/copywriter/SKILL.md` | App copy, strings, notifications, descriptions |
| `subscription-billing` | `.agent/skills/subscription-billing/SKILL.md` | Google Play Billing, IAP, subscriptions |
| `i18n-localization` | `.agent/skills/i18n-localization/SKILL.md` | Multilingual support, Android strings.xml localization |

---

## 🛠️ The Core Development Loop with Multi-Agent Team

```
💡 User Idea
     │
     ▼
1. /brainstorm (scrum_secretary + ui_ux_designer)
   - Clarify requirements, create User Story & Acceptance Criteria
   - Record in docs/meetings/YYYY-MM-DD-title.md & docs/backlog.md
     │
     ▼
2. /write-plan (scrum_secretary + android_core_dev)
   - Break spec into 2–5 min tasks with file paths and test criteria
   - Record in docs/backlog.md
     │
     ▼
3. /execute-plan (android_core_dev + android_ui_dev)
   - Core: TDD (RED → GREEN → REFACTOR) for Data/Domain/ViewModel
   - UI: Jetpack Compose screens & components with @Preview
   - Human checkpoints for verification
     │
     ▼
4. /code-review (code-reviewer + scrum_secretary)
   - Validate implementation against plan and standards
   - Update docs/backlog.md (Done) & write docs/adr/ if architectural
     │
     ▼
5. Finish & Report (scrum_secretary -> User)
```

## ⚖️ Instruction Priority

1. **User's explicit instructions** — highest priority
2. **Superpowers skills & Team agent guidelines** — override default behavior
3. **Default system behavior** — lowest priority

## 🔑 Key Engineering Principles

- **YAGNI**: Don't build what isn't needed yet.
- **TDD Always**: Write failing tests first, make them pass, then refactor.
- **Documentation First**: Sync with `docs/meetings/` and `docs/backlog.md` continuously.
- **Evidence Over Claims**: Verify before declaring success (`./gradlew test`, `@Preview`).
