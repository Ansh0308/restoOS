# Phase 05 Overview — Team-Based Implementation Plan

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Phase:** Phase 05 — Team-Based Implementation Roadmap, Parallel Development, Task Allocation & Prompt Pack  
**Team:** Ansh, Bhavin, Trith (3 equal developers)  
**Last Updated:** 2026-12-02  

---

## 1. Purpose & Authority
This pack is the **authoritative team execution roadmap** for RestoOS once approved by the project owner. It refines [23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md](../02-TECHNICAL-ARCHITECTURE/23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md) (`IMP-1.1`–`IMP-3.4`) into **6 dependency-aware execution phases (`EXEC-01`–`EXEC-06`)** with **18 vertical tasks (`T-01.1`–`T-06.3`)**, individual TODOs, conflict-free progress logs, and copy-paste AI IDE prompts for Ansh, Bhavin, and Trith.

## 2. Document Index (`DOC/05-TEAM-IMPLEMENTATION-PLAN/`)

| # | File | Purpose |
|---|---|---|
| 00 | [00-PHASE-05-OVERVIEW.md](./00-PHASE-05-OVERVIEW.md) | Purpose, scope, and master index |
| 01 | [01-PRE-IMPLEMENTATION-READINESS-AUDIT.md](./01-PRE-IMPLEMENTATION-READINESS-AUDIT.md) | Predecessor phase audit (Phases 01–04, dataset, Git, tools) |
| 02 | [02-FEATURE-AND-REQUIREMENT-INVENTORY.md](./02-FEATURE-AND-REQUIREMENT-INVENTORY.md) | Complete inventory of `FR-001`–`040`, `SUP-*`, `NFR-*` |
| 03 | [03-MASTER-IMPLEMENTATION-ROADMAP.md](./03-MASTER-IMPLEMENTATION-ROADMAP.md) | 6-phase (`EXEC-01`–`06`) roadmap mapped to Stages 1–3 |
| 04 | [04-TEAM-ALLOCATION-AND-WORKLOAD-BALANCE.md](./04-TEAM-ALLOCATION-AND-WORKLOAD-BALANCE.md) | Effort model (90 pts), Ansh/Bhavin/Trith balance (31.1%/34.4%/34.4%) |
| 05 | [05-MODULE-OWNERSHIP-MATRIX.md](./05-MODULE-OWNERSHIP-MATRIX.md) | Primary owner, reviewer, packages, tables & APIs per module |
| 06 | [06-PARALLEL-DEVELOPMENT-AND-CONTRACT-STRATEGY.md](./06-PARALLEL-DEVELOPMENT-AND-CONTRACT-STRATEGY.md) | Contract-first interfaces, mocks, fixtures & replacement gates |
| 07 | [07-DEPENDENCY-GRAPH-AND-CRITICAL-PATH.md](./07-DEPENDENCY-GRAPH-AND-CRITICAL-PATH.md) | Mermaid dependency graph & critical path to MVP |
| 08 | [08-SHARED-FILES-AND-MIGRATION-COORDINATION.md](./08-SHARED-FILES-AND-MIGRATION-COORDINATION.md) | Shared-file ownership & Flyway sequential migration allocation |
| 09 | [09-GIT-COLLABORATION-AND-PEER-REVIEW.md](./09-GIT-COLLABORATION-AND-PEER-REVIEW.md) | Feature branches, PR rules & 3-way peer review rotation |
| 10 | [10-LOCAL-DEVELOPMENT-ENVIRONMENT-GUIDE.md](./10-LOCAL-DEVELOPMENT-ENVIRONMENT-GUIDE.md) | Independent local Java 21 / Docker / PG 16 setup per developer |
| 11 | [11-SKILL-ACTIVATION-AND-AI-EXECUTION-MATRIX.md](./11-SKILL-ACTIVATION-AND-AI-EXECUTION-MATRIX.md) | Verified global & `.agents/skills/` activation per task |
| 12 | [12-SYNTHETIC-DATASET-INTEGRATION-PLAN.md](./12-SYNTHETIC-DATASET-INTEGRATION-PLAN.md) | `RESTOOS-DEMO-DATA/` (`The Urban Fork`) mapping & QA isolation |
| 13 | [13-INTEGRATION-GATES-AND-RELEASE-MILESTONES.md](./13-INTEGRATION-GATES-AND-RELEASE-MILESTONES.md) | `GATE-01`–`GATE-06` checkpoints & `GATE-05-MVP` milestone |
| 14 | [14-TEAM-REQUIREMENTS-TRACEABILITY-MATRIX.md](./14-TEAM-REQUIREMENTS-TRACEABILITY-MATRIX.md) | `FR`/`SUP`/`NFR` → Task → Developer → Module → Gate → Test |
| 15 | [15-ACADEMIC-CONTRIBUTION-TRACKER.md](./15-ACADEMIC-CONTRIBUTION-TRACKER.md) | Fair OOAD & viva contribution evidence structure |
| 16 | [16-OPEN-QUESTIONS-RISKS-AND-BLOCKERS.md](./16-OPEN-QUESTIONS-RISKS-AND-BLOCKERS.md) | Unresolved dependencies, risks & mitigations |
| 17 | [17-MASTER-TEAM-TODO.md](./17-MASTER-TEAM-TODO.md) | All 18 tasks grouped by phase & developer |
| 18 | [18-EXECUTION-PROMPT-INDEX.md](./18-EXECUTION-PROMPT-INDEX.md) | Links to all 24 developer & integration prompts in `PHASES/` |
| 19 | [19-PHASE-05-APPROVAL-CHECKLIST.md](./19-PHASE-05-APPROVAL-CHECKLIST.md) | Roadmap, fairness & owner approval gate |
| 20 | [20-PROGRESS-AND-HANDOFF.md](./20-PROGRESS-AND-HANDOFF.md) | Current state & exact next action (`EXEC-01`) |
| — | [TASK-REGISTER.json](./TASK-REGISTER.json) | Machine-readable JSON task register (`T-01.1`–`T-06.3`) |
| — | `TEAM/` & `PROGRESS/` | Individual `*-TODO.md` and `*-PROGRESS.md` files |
| — | `PHASES/EXEC-01..06/` | Phase execution docs, developer prompts & integration prompts |

