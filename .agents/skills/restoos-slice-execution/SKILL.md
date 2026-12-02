---
name: restoos-slice-execution
description: Execute one authorised RestoOS implementation slice (IMP-x.y) at a time with strict scope, verification, and stop-gate discipline.
---

# RestoOS Slice Execution

## When to Use
Activate whenever executing an approved implementation slice (`IMP-1.1` through `IMP-3.4`).

## Mandatory 11-Step Workflow
1. Load context (`restoos-context-loader`).
2. Confirm exact slice ID, scope, and exclusions in `23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md`.
3. Select and read relevant global + project-local skills.
4. Present a concise implementation plan.
5. Write tests first for business invariants/failure cases where practical.
6. Implement the smallest maintainable solution.
7. Run `./mvnw test` and required verification gates.
8. Review diff for security, concurrency, financial accuracy, and scope.
9. Update traceability, progress, and handoff docs.
10. Inspect `git status` and diff (no secrets or unapproved dataset imports).
11. Report actual results and **stop**—never auto-start the next slice.

