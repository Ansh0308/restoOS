---
name: restoos-context-loader
description: Reconstruct RestoOS project context from AGENTS.md, DOC/PROJECT_CONTEXT_INDEX.md, git state, and approved phase docs before starting any implementation slice.
---

# RestoOS Context Loader

## When to Use
Activate at the start of every new AI IDE session or before beginning any implementation slice (`IMP-*`).

## Mandatory Steps
1. Run `git status` and `git log -n 5 --oneline`.
2. Read `AGENTS.md` and `DOC/PROJECT_CONTEXT_INDEX.md`.
3. Read `DOC/02-TECHNICAL-ARCHITECTURE/23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md` and the latest `PROGRESS-AND-HANDOFF.md` to identify the exact authorised slice.
4. Load only the relevant requirements (`DOC/01-PRODUCT-DEFINITION/02-PRODUCT-REQUIREMENTS-DOCUMENT.md`), architecture (`DOC/02-TECHNICAL-ARCHITECTURE/`), and design tokens (`DOC/03-DESIGN-SYSTEM/04-DESIGN-TOKENS.json`) for that slice.
5. Inspect existing code and test results so completed work is never duplicated or overwritten.

