# Skill Security and Maintenance Policy — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Source-of-Truth Precedence
1. Explicit owner instructions
2. Approved RestoOS requirements (`DOC/01-PRODUCT-DEFINITION/`)
3. Approved architecture & ADRs (`DOC/02-TECHNICAL-ARCHITECTURE/`)
4. Approved design system (`DOC/03-DESIGN-SYSTEM/`)
5. Current authorised implementation slice
6. Repository engineering rules (`AGENTS.md`)
7. Compatible third-party global skills (`%USERPROFILE%\.gemini\config\skills\`)

*Rule:* If any third-party skill recommends React, Tailwind, MySQL, Spring Boot 4-only APIs, `ddl-auto=update`, or microservices, **RestoOS's approved architecture overrides the skill**.

## 2. Security, Pinning & Maintenance Rules
- **Trusted Upstream Sources Only:** Installed from official GitHub repositories at **pinned commit SHAs** (`02-GLOBAL-SKILL-INVENTORY-AND-SOURCE-REGISTER.md`).
- **No Unreviewed Remote Execution:** No `curl | sh` or dynamic remote guideline execution; `web-design-guidelines` uses its bundled local reference.
- **No Auto-Updates:** Never auto-update global skills mid-project; inspect upstream diffs before bumping a pinned SHA.
- **Global vs. Local Separation:** Global skills live outside Git in `%USERPROFILE%\.gemini\config\skills\`; only RestoOS-specific skills (`.agents/skills/`) belong in the project repository.
- **Uninstall / Rollback:** Removing any global skill is a single folder deletion in `%USERPROFILE%\.gemini\config\skills\<skill-name>`.

