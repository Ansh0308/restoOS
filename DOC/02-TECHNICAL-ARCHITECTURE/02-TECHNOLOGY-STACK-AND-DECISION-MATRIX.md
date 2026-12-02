# Technology Stack and Decision Matrix

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Verification Date:** 2026-12-02  

---

## 1. Verified Technology Matrix

| Layer | Technology | Recommended Version / Family | Java / Boot / PG Compatibility | Purpose & Justification | Licence | Maintenance & Source |
|---|---|---|---|---|---|---|
| **Language** | Java | **Java 21 LTS** | Native baseline *(Note: local dev machine currently has JDK 1.8 on PATH; JDK 21 required at Phase 4)* | Mandatory OOAD language; virtual threads, records, sealed classes | GPLv2+CE (OpenJDK) | LTS until 2029+; [openjdk.org](https://openjdk.org) |
| **Core Framework** | Spring Boot | **Spring Boot 3.5.x** *(single selected release line)* | Java 17–21+; manages JPA, Security, MVC, Flyway, STOMP, Testcontainers via BOM | Auto-config, DI, transactions, security, unified BOM management | Apache 2.0 | [spring.io](https://spring.io/projects/spring-boot) |
| **Web & Views** | Spring MVC + Thymeleaf | Managed by Spring Boot BOM | Java 21 / Boot 3.x | Server-rendered HTML views without SPA build complexity | Apache 2.0 | [thymeleaf.org](https://www.thymeleaf.org) |
| **UI Styling & Charts** | Bootstrap 5 + Chart.js | **Bootstrap 5.3.x**, **Chart.js 4.x** | Browser-side CSS/JS | Responsive mobile/KDS/owner UI + analytics charts | MIT | [getbootstrap.com](https://getbootstrap.com), [chartjs.org](https://www.chartjs.org) |
| **Security** | Spring Security | Managed by Spring Boot BOM | Boot 3.x | Auth, BCrypt/Argon2, RBAC, CSRF, session/cookie protection | Apache 2.0 | [spring.io](https://spring.io/projects/spring-security) |
| **Database** | PostgreSQL | **PostgreSQL 16** (`postgres:16-alpine`) | Confirmed DB (`DEC-002`); supported until **Nov 9, 2028** | Chosen over PG 17 for broadest Testcontainers, Flyway & hosting stability; ACID `NUMERIC`, partial UQ indexes | PostgreSQL Licence | [postgresql.org](https://postgresql.org) |
| **ORM & Migrations** | Spring Data JPA / Hibernate + Flyway | Boot 3.5 BOM (`flyway-core` + `flyway-database-postgresql`) | Boot 3.5 requires `flyway-database-postgresql` | Entity mapping, optimistic locking, versioned SQL migrations | Apache 2.0 / LGPL | [documentation.red-gate.com/fd](https://documentation.red-gate.com/fd) |
| **Real-Time** | WebSocket / STOMP | `spring-boot-starter-websocket` | Boot 3.x | Push orders, item readiness, waiter calls, bill updates | Apache 2.0 | [spring.io](https://docs.spring.io) |
| **QR Generation** | ZXing (`core` + `javase`) | **3.5.x** (e.g., 3.5.3) | Java 8–21 | Generate table QR PNG/SVG server-side | Apache 2.0 | [github.com/zxing/zxing](https://github.com/zxing/zxing) |
| **Payments** | Razorpay Java SDK | **`razorpay-java` 1.4.x** (verify latest on Central) | Java 8–21 | Server-side orders, dynamic QR/links, signature verify, refunds | MIT | [razorpay.com/docs](https://razorpay.com/docs/payments/server-integration/java/) |
| **API Docs** | SpringDoc OpenAPI | **2.8.x** (`springdoc-openapi-starter-webmvc-ui`) | Boot 3.4 / 3.5 | Auto-generated OpenAPI 3 & Swagger UI for JSON/webhook APIs | Apache 2.0 | [springdoc.org](https://springdoc.org) |
| **Testing** | JUnit 5, Mockito, Testcontainers | Managed by Boot BOM (`spring-boot-testcontainers`) | Java 21 + Docker | Unit tests + real PostgreSQL container integration tests | EPL / MIT | [testcontainers.com](https://testcontainers.com) |
| **Build & Infra** | Maven + Docker Compose | Maven 3.9.x, Docker Compose v2 | Local dev confirmed | Reproducible builds & local PostgreSQL container | Apache 2.0 | [maven.apache.org](https://maven.apache.org) |

*Note on Standard Java/Spring Capabilities:* Validation (`jakarta.validation`), scheduling, HTTP client (`RestClient`), and JSON (`Jackson` via Boot) are already provided by Spring Boot—no extra utility libraries (e.g., Guava, Apache Commons) are needed unless a concrete gap arises.

---

## 2. Architecture Comparison

| Criterion | 1. Java Modular Monolith + Thymeleaf (`SELECTED`) | 2. Java REST API + Separate React/Vue SPA | 3. Java Microservices |
|---|---|---|---|
| **OOAD & Academic Fit** | Excellent — clean domain model, cohesive packages, easy to defend | Good backend, but splits UI state & doubles build complexity | Poor for MVP — distributed complexity obscures domain OOAD |
| **Transaction Consistency** | Single PostgreSQL ACID boundary across order, bill, payment | Same backend ACID, but extra CORS/JWT/CSRF surface | Distributed sagas/eventual consistency — risky for billing |
| **Real-Time & Security** | Spring Security session + STOMP natively integrated | Requires token/CORS orchestration across two servers | Requires external broker (Kafka/RabbitMQ) & API gateway |
| **Dev & Deployment** | Single JAR + PostgreSQL container; fast iteration | Two build pipelines & Node toolchain | High DevOps overhead (service discovery, K8s) |
| **Future Expansion** | Modules can extract cleanly if ever needed | High initial overhead | Premature for single-restaurant deployment |

