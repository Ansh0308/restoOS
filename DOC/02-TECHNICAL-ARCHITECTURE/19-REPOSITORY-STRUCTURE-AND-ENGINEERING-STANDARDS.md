# Repository Structure and Engineering Standards — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Proposed Repository Layout (Documentation Plan Only — Not Scaffolded)

```text
restoOS/
├── AGENTS.md                           # AI IDE continuity & engineering rules
├── README.md                           # Project overview
├── DOC/
│   ├── PROJECT_CONTEXT_INDEX.md        # Master context entry point
│   ├── Restaurant_ERP_*                # Preserved original academic sources
│   ├── 01-PRODUCT-DEFINITION/          # Approved Phase 01 pack (20 docs)
│   └── 02-TECHNICAL-ARCHITECTURE/      # Phase 02 pack (28 docs + DIAGRAMS/)
├── pom.xml                             # [Future IMP-1.1] Maven build (Java 21, Spring Boot)
├── compose.yaml                        # [Future IMP-1.1] Local PostgreSQL Docker Compose
└── src/
    ├── main/java/com/restoos/...       # Feature-oriented modular monolith packages
    ├── main/resources/
    │   ├── application.yml             # Base + profile configs (dev, test, prod)
    │   ├── db/migration/               # Flyway SQL migrations (V1__..., V2__...)
    │   ├── templates/                  # Thymeleaf views (customer/, kds/, waiter/, admin/)
    │   └── static/                     # CSS, JS, Bootstrap, Chart.js assets
    └── test/java/com/restoos/...       # JUnit 5, Mockito, Testcontainers tests
```

## 2. Git & Engineering Standards
- **Branching:** Simple feature/slice branches (`feat/imp-1.1-scaffold`, `feat/imp-1.2-menu-qr`) merged into `main` after tests pass.
- **Commits:** Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`).
- **Secrets:** `.env`, local credentials, and Razorpay keys must be in `.gitignore` and never committed.
- **Quality Gate:** All unit + Testcontainers integration tests (`mvn test`) must pass before merging/committing an implementation slice.

