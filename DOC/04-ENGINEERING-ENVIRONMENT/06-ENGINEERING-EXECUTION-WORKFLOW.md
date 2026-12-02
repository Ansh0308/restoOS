# Engineering Execution Workflow — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## Mandatory 11-Step Slice Workflow

1. **Context Loading:** Read `AGENTS.md`, `DOC/PROJECT_CONTEXT_INDEX.md`, `23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md`, and the latest `PROGRESS-AND-HANDOFF.md`. Inspect `git status` and `git log -n 5 --oneline`.
2. **Scope Verification:** Confirm exact slice ID (`IMP-x.y`), requirements, dependencies, exclusions, and Definition of Done.
3. **Skill Selection:** Select and read only the relevant global and `.agents/skills/restoos-*` skills from [05-SKILL-ACTIVATION-MATRIX.md](./05-SKILL-ACTIVATION-MATRIX.md).
4. **Implementation Plan:** Present a concise, slice-scoped plan without repeating Phase 01–03 docs.
5. **Test-First Development (Where Appropriate):** Write JUnit/Testcontainers tests for domain invariants, constraints, security, and failure paths first; skip mechanical TDD for trivial config/docs.
6. **Implementation:** Write the smallest maintainable Java 21 / Spring Boot 3.5.x / Thymeleaf solution aligned with `04-JAVA-MODULE-AND-PACKAGE-ARCHITECTURE.md`.
7. **Verification:** Run `./mvnw test`, real PostgreSQL Testcontainers integration tests, and browser/a11y checks where UI is involved.
8. **Review:** Audit diff for correctness, RBAC, PostgreSQL integrity, `@Version` concurrency, `BigDecimal` precision, accessibility, and scope. Fix defects.
9. **Documentation:** Update traceability, test evidence, `ADR-*` (if any), and `PROGRESS-AND-HANDOFF.md`.
10. **Git Review:** Check `git status` and diff; ensure zero secrets, zero unintended `RESTOOS-DEMO-DATA/` changes, and commit only when authorised.
11. **Stop Condition:** Report actual results and **stop**—never auto-start the next slice without owner authorisation.

