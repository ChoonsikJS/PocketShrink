# CLAUDE.md

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

> **TL;DR — 4 rules to always follow:**
> 1. **Think first** — State assumptions, ask when unclear, present tradeoffs before acting.
> 2. **Simplicity** — Minimum code that solves the problem. If it could be 50 lines, don't write 200.
> 3. **Surgical** — Touch only what the request requires. Don't improve adjacent code.
> 4. **Verify** — Define success criteria upfront. Don't claim done without running the check.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

## 5. Use Jev When It Helps

**Use TypeSafe Jev whenever it would actually help; skip it when it wouldn't.**

- Good fits: triaging a new requirement, breaking down the backlog, first-pass crash log triage. Run `node scripts/jev-backlog-triage.mjs query "<text>" | backlog [--all] | crash "<log>" | crash --file <path>`.
- Skip it when code or a direct read already settles the question.
- Treat Jev answers as inputs to your judgment, not decisions.
- If the output says `LOCAL_FALLBACK`, no Jev call was made (no `TYPESAFE_API_KEY`); say so instead of calling it a Jev result.
- API key: `TYPESAFE_API_KEY` env var, or the git-ignored `.env` / `local.properties` (`typesafe.api.key=`). Never commit it.
- When writing new Jev questions, use the TypeSafe plugin's `typesafe-ai` skill.

## 6. Project Workflow

- **Bugs:** before writing a fix, present root cause, evidence, proposed fix, and risk, then wait for the user's OK.
- **Git:** commit or push only when the user asks.
- **"내가 테스트 해볼게"** → run the `/test-apk` skill (`.claude/skills/test-apk/`).
- **"퇴근하기전에 깃에 올려놔"** → run the `/eod-push` skill (`.claude/skills/eod-push/`).
- **Docs:** meeting notes go in `docs/meetings/YYYY-MM-DD-<topic>.md`, task status in `docs/backlog.md`, architecture decisions in `docs/adr/NNNN-<title>.md` (use `docs/adr/TEMPLATE.md`), and UI specs in `docs/design/`.
- **Verify:** run `./gradlew test` (and build when UI changed) before claiming done.

## 7. Android Code Conventions

- **Layers** (`app/src/main/java/com/pocketshrink/app/`): `feature/` (Compose screens + ViewModels), `domain/` (models, repository interfaces, use cases; pure Kotlin), `data/` (Room DAOs, MediaStore, repository impls), `core/` (zip engine, archive service, shared base), plus `di/`, `navigation/`, `ui/` (theme, shared components). UI never calls DB, storage, or zip directly.
- **MVI** (ADR-0002): ViewModels extend `core/common/base/BaseViewModel<S : UiState, E : UiEvent, SE : UiSideEffect>`. Name them `<Feature>UiState` / `<Feature>UiEvent` / `<Feature>UiSideEffect`. Update state with `setState { }` and send one-shot effects with `emitSideEffect()`; don't add parallel flows.
- **Compose:** a stateful `<Feature>Screen` (gets the ViewModel) wraps stateless content that takes state + lambdas. Reusable composables take `modifier: Modifier = Modifier` as their first optional parameter. Give lazy list items stable `key`s. Use `MaterialTheme` tokens and `stringResource`, not hard-coded colors, sizes, or strings.
- **DI / async:** Hilt constructor injection. Do I/O on `Dispatchers.IO`; launch coroutines from `viewModelScope`, `LaunchedEffect`, or `rememberCoroutineScope`, never ad-hoc scopes in composables. Don't hold `Context` or `View` in a ViewModel.

---

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.
