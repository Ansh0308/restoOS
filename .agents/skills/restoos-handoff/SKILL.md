---
name: restoos-handoff
description: Maintain RestoOS cross-IDE continuity by recording actual completed work, test evidence, decisions, blockers, and next approved slice.
---

# RestoOS Handoff

## When to Use
Activate at the end of every implementation slice or session before stopping.

## Mandatory Updates
Update `DOC/PROJECT_CONTEXT_INDEX.md` and the active `PROGRESS-AND-HANDOFF.md` with:
- Exact completed work and files changed.
- Actual executed test commands and observed pass/fail counts.
- Any new `ADR-*` or `DEC-*` decisions.
- Unresolved blockers and external dependencies.
- Current `git status` / branch / commit state.
- Exact next authorised slice ID.

