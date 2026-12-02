# Global Skill Inventory and Source Register — RestoOS

**Document Status:** `VERIFIED SOURCE` — `INSTALLED`  
**Global Skills Directory:** `%USERPROFILE%\.gemini\config\skills\`  
**Last Updated:** 2026-12-02  

---

## 1. Installed Global Skills (`21` Total: `5` Pre-Existing + `16` Newly Installed)

| Skill Name | Source Repository | Exact Path | Pinned Revision (SHA) | Licence | Compatibility & Notes | Status |
|---|---|---|---|---|---|---|
| `ui-ux-pro-max` | `nextlevelbuilder/ui-ux-pro-max-skill` | `ui-ux-pro-max` | Pre-existing | MIT | Python 3.14.3 verified; RestoOS tokens override palette | `ALREADY INSTALLED` |
| `frontend-design` | `anthropics/skills` | `skills/frontend-design` | Pre-existing | See `LICENSE.txt` | Compatible with Thymeleaf/Bootstrap | `ALREADY INSTALLED` |
| `accessibility-review` | Pre-existing global | `accessibility-review` | Pre-existing | — | WCAG 2.2 AA audit guidance | `ALREADY INSTALLED` |
| `code-review` | Pre-existing global | `code-review` | Pre-existing | — | Security/perf/correctness review | `ALREADY INSTALLED` |
| `documentation-spec-writing` | Pre-existing global | `documentation-spec-writing` | Pre-existing | — | Technical docs & ADRs | `ALREADY INSTALLED` |
| `java-springboot` | `github/awesome-copilot` | `skills/java-springboot` | `248b8a4c2574212218cf6b219c9d8c6eca1eefca` | MIT | Supports Boot 3.5.x & Boot 4 (follow Boot 3.5 notes) | `INSTALLED` |
| `create-spring-boot-java-project` | `github/awesome-copilot` | `skills/create-spring-boot-java-project` | `248b8a4c2574212218cf6b219c9d8c6eca1eefca` | MIT | `IMP-1.1` scaffold; Flyway overrides `ddl-auto=update` | `INSTALLED` |
| `java-hibernate-jpa` | `github/awesome-copilot` | `skills/java-hibernate-jpa` | `248b8a4c2574212218cf6b219c9d8c6eca1eefca` | MIT | Framework-neutral Hibernate 6+ / Jakarta Persistence | `INSTALLED` |
| `spring-security` | `github/awesome-copilot` | `skills/spring-security` | `248b8a4c2574212218cf6b219c9d8c6eca1eefca` | MIT | Supports Spring Security 6.x (Spring Boot 3.5.x) | `INSTALLED` |
| `spring-boot-testing` | `github/awesome-copilot` | `skills/spring-boot-testing` | `248b8a4c2574212218cf6b219c9d8c6eca1eefca` | MIT | Use Boot 3.x column (`@MockitoBean`, JUnit 5, Testcontainers) | `INSTALLED` |
| `java-testcontainers` | `github/awesome-copilot` | `skills/java-testcontainers` | `248b8a4c2574212218cf6b219c9d8c6eca1eefca` | MIT | Requires Docker Engine running | `INSTALLED` |
| `postgresql-best-practices` | `microsoft/postgres-skills` | `plugin/skills/postgresql-best-practices` | `b7908c0b53b2a292fb8286d4d4bdba7ea4690291` | MIT | Use PostgreSQL rules; ignore Azure-specific hosting | `INSTALLED` |
| `web-design-guidelines` | `vercel-labs/agent-skills` | `skills/web-design-guidelines` | `5a37a6329fbad3666c3207392a6a7c0110e92efb` | MIT | Bundled `references/command.md` (no dynamic remote fetch) | `INSTALLED` |
| `accessibility` | `addyosmani/web-quality-skills` | `skills/accessibility` | `afa8da942115f2961fdbfa80807ea0b232ff6c00` | MIT | WCAG 2.2 guidance | `INSTALLED` |
| `web-quality-audit` | `addyosmani/web-quality-skills` | `skills/web-quality-audit` | `afa8da942115f2961fdbfa80807ea0b232ff6c00` | MIT | Evidence-led audit (ignore SEO where inapplicable) | `INSTALLED` |
| `test-driven-development` | `obra/superpowers` | `skills/test-driven-development` | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Use for domain invariants & failure paths | `INSTALLED` |
| `systematic-debugging` | `obra/superpowers` | `skills/systematic-debugging` | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Root-cause diagnosis | `INSTALLED` |
| `requesting-code-review` | `obra/superpowers` | `skills/requesting-code-review` | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Pre-completion diff review | `INSTALLED` |
| `verification-before-completion` | `obra/superpowers` | `skills/verification-before-completion` | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Evidence before completion claims | `INSTALLED` |
| `executing-plans` | `obra/superpowers` | `skills/executing-plans` | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Inline slice execution (never restarts Phase 01–03) | `INSTALLED` |
| `playwright-cli` | `microsoft/playwright-cli` | `skills/playwright-cli` | `bca79d3697a752a0b7fbfaeb09bcff18b9dab0a2` | Apache-2.0 | `SKILL.md` installed; CLI/browser binaries deferred until E2E | `INSTALLED` |

## 2. Rejected / Excluded Candidates
- **Rejected for Scope:** Quarkus, GraalVM native-image, Azure-specific, React/Next.js/Vue, SEO/marketing, and Supabase skills (incompatible with RestoOS Java 21 + Spring Boot 3.5.x + Thymeleaf + PostgreSQL 16 architecture).

