# Implementation Readiness Checklist — RestoOS

**Document Status:** `REVIEW REQUIRED`  
**Overall Readiness:** `AMBER` *(Skills ready; Docker Desktop daemon stopped & JDK 1.8 ahead of JDK 21 on PATH; Phase 03 logo artwork review pending)*  
**Last Updated:** 2026-12-02  

---

- [x] **Global Skills (`21`):** 5 pre-existing retained + 16 pinned upstream skills installed in `%USERPROFILE%\.gemini\config\skills\`.
- [x] **Project-Local Skills (`10`):** Created in `.agents/skills/restoos-*/SKILL.md`.
- [x] **Java 21 JDK:** Present at `C:\Program Files\Java\jdk-21` (`JAVA_HOME` set).
- [ ] **Java 21 PATH Priority:** Move `C:\Program Files\Java\jdk-21\bin` ahead of RedHat JDK 1.8 on `PATH` (or verify `mvnw` uses `JAVA_HOME`).
- [ ] **Docker Engine Running:** Start Docker Desktop (`docker info` currently fails because daemon is stopped).
- [ ] **IDE Session Reload:** Start new Antigravity session to discover newly installed skills.
- [ ] **Phase 03 Final Logo Sign-Off:** Owner visual sign-off on `logo-concept-1-*.svg`.
- [x] **Synthetic Dataset Boundary:** `RESTOOS-DEMO-DATA/` preserved untouched (`NOT IMPORTED`).
- [x] **No Premature Code:** Zero `pom.xml`, Java source, Flyway SQL, or containers created.

