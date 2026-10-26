---
name: eod-push
description: End-of-day sync — commit all of today's work (code, docs/meetings, docs/backlog.md), push to origin, and give a daily report. Use when the user says "퇴근하기전에 깃에 올려놔" or runs /eod-push. Saying it is the user's approval to commit and push.
---

# /eod-push

1. **Check what will go in.** Run `git status --short` and `git diff --stat`.
   - Never commit secrets: `.env*` (except `.env.example`), `local.properties`, `*.local.yml`, `*.key`, `*.pem`, or anything that looks like an API key. If one shows up, stop and ask.
   - Leave build output and stray temp files alone. Mention them in the report.

2. **Sync the backlog.** If today's finished work isn't marked done in `docs/backlog.md`, update it first so it goes into the same push.

3. **Commit.** Make one commit per logical change, not one giant commit. Match the repo's message style: `type(scope): 한국어 요약`, e.g. `fix(swipe): ...`, `docs: ...`.

4. **Push** the current branch: `git push -u origin HEAD`.
   - If the push is rejected, stop and report. Never force-push, and never rebase or merge to get around it.

5. **Daily report** (Korean, short):
   - **오늘 완료:** today's commits (`git log --since=midnight --oneline`), grouped by feature.
   - **남은 작업:** open items in `docs/backlog.md` (unchecked boxes and rows not marked Done).
   - **주의:** anything left uncommitted, failing tests, or a rejected push.
