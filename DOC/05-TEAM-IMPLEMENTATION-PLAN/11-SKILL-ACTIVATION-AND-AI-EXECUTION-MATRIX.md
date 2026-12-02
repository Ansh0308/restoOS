# Skill Activation and AI Execution Matrix — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

Maps each task to verified skills from [02-GLOBAL-SKILL-INVENTORY-AND-SOURCE-REGISTER.md](../04-ENGINEERING-ENVIRONMENT/02-GLOBAL-SKILL-INVENTORY-AND-SOURCE-REGISTER.md) and [09-PROJECT-LOCAL-SKILL-INDEX.md](../04-ENGINEERING-ENVIRONMENT/09-PROJECT-LOCAL-SKILL-INDEX.md). *(Fallback if a global skill is missing on a teammate's machine: follow `AGENTS.md`, `DOC/` architecture/design specs, and official Spring/PostgreSQL/Razorpay docs.)*

| Tasks | Mandatory Global Skills | Mandatory Local Skills |
|---|---|---|
| `T-01.1`–`01.3` (`EXEC-01`) | `create-spring-boot-java-project`, `java-springboot`, `postgresql-best-practices`, `ui-ux-pro-max`, `frontend-design` | `restoos-context-loader`, `restoos-java-engineering`, `restoos-database-migrations`, `restoos-design-system`, `restoos-slice-execution` |
| `T-02.1`, `T-02.2`, `T-02.3` (`EXEC-02`) | `java-springboot`, `spring-security`, `java-hibernate-jpa`, `postgresql-best-practices`, `spring-boot-testing`, `frontend-design`, `accessibility` | `restoos-java-engineering`, `restoos-database-migrations`, `restoos-security-review`, `restoos-design-system`, `restoos-testing` |
| `T-03.1`, `T-03.2`, `T-03.3` (`EXEC-03`) | `java-springboot`, `java-hibernate-jpa`, `spring-boot-testing`, `test-driven-development` | `restoos-java-engineering`, `restoos-database-migrations`, `restoos-testing`, `restoos-slice-execution` |
| `T-04.1`, `T-04.2`, `T-04.3` (`EXEC-04`) | `java-springboot`, `java-hibernate-jpa`, `spring-boot-testing`, `frontend-design`, `accessibility` | `restoos-realtime-operations`, `restoos-security-review`, `restoos-design-system`, `restoos-testing` |
| `T-05.1`, `T-05.2`, `T-05.3` (`EXEC-05`) | `java-springboot`, `spring-security`, `spring-boot-testing`, `java-testcontainers`, `playwright-cli`, `web-quality-audit`, `verification-before-completion` | `restoos-razorpay-integration`, `restoos-testing`, `restoos-design-system`, `restoos-handoff` |
| `T-06.1`, `T-06.2`, `T-06.3` (`EXEC-06`) | `java-springboot`, `java-hibernate-jpa`, `postgresql-best-practices`, `spring-boot-testing` | `restoos-java-engineering`, `restoos-database-migrations`, `restoos-testing`, `restoos-handoff` |
| **All PRs / Debug** | `systematic-debugging`, `requesting-code-review`, `verification-before-completion` | `restoos-slice-execution`, `restoos-handoff` |

