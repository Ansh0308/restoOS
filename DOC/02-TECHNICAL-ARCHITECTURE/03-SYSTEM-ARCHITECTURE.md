# System Architecture — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Architectural Style
RestoOS is a **single-restaurant-per-deployment Modular Monolith** built on **Java 21 LTS + Spring Boot + PostgreSQL** (`ADR-001`). It serves four browser surfaces (Customer Mobile, Kitchen Display, Generalised Waiter, Owner/Manager/Cashier Portal) from one deployable application with strict internal module boundaries.

---

## 2. System Context Diagram

```mermaid
flowchart LR
    CUS[Customer Mobile Browser] -->|HTTPS + STOMP/WSS| APP[RestoOS Spring Boot Application]
    KIT[Kitchen Display Browser] -->|HTTPS + STOMP/WSS| APP
    WTR[Waiter Mobile/Tablet Browser] -->|HTTPS + STOMP/WSS| APP
    OWN[Owner / Manager / Cashier Browser] -->|HTTPS + STOMP/WSS| APP
    APP -->|JDBC / JPA / Flyway| DB[(PostgreSQL Database)]
    APP -->|HTTPS REST API| RZP[Razorpay Payment Gateway]
    RZP -->|Signed HTTPS Webhooks| APP
    APP -->|Local Storage Abstraction| FS[(Menu Media Storage)]
```

*Editable source:* [system-context.mmd](./DIAGRAMS/ARCHITECTURE/system-context.mmd)

---

## 3. Container & Layered Logical Architecture

```mermaid
flowchart TB
    subgraph Client Browsers
        B1[Customer Mobile Web - Thymeleaf/BS5/JS]
        B2[Kitchen Display - Thymeleaf/BS5/JS]
        B3[Waiter Floor Web - Thymeleaf/BS5/JS]
        B4[Owner/Manager/Cashier - Thymeleaf/BS5/Chart.js]
    end

    subgraph RestoOS Java 21 Modular Monolith
        SEC[Spring Security & Customer Session Filter]
        WEB[Presentation Layer: Spring MVC + Thymeleaf + JSON Controllers + Webhook Controller]
        WS[Real-Time Gateway: WebSocket / STOMP Broker]
        SVC[Application & Domain Layer: 13 MVP Feature Modules + 4 Future ERP Modules]
        PERS[Persistence Layer: Spring Data JPA / Hibernate + Flyway]
        ADP[Integration Adapters: Razorpay / Mock + ZXing + MediaStorage]
    end

    DB[(PostgreSQL 16/17)]
    RZP[Razorpay Cloud]

    B1 & B2 & B3 & B4 -->|HTTPS| SEC --> WEB
    B1 & B2 & B3 & B4 <-->|WSS / STOMP| SEC --> WS
    WEB --> SVC
    SVC --> WS
    SVC --> PERS --> DB
    SVC --> ADP --> RZP
    RZP -->|Webhook| WEB
```

*Editable source:* [container-architecture.mmd](./DIAGRAMS/ARCHITECTURE/container-architecture.mmd)

---

## 4. Component Responsibilities & Boundaries

| Layer / Component | Responsibility | Strict Boundary |
|---|---|---|
| **Presentation (`Web` / `Controllers`)** | Render Thymeleaf views, parse/validate HTTP/JSON DTOs, verify CSRF/auth, return HTTP responses. | Zero business rules, zero financial math, zero direct multi-table JPA mutations. |
| **Security Layer** | Staff form-login RBAC (`Spring Security`) + custom `CustomerSession` cookie filter + WebSocket channel interceptors. | All permissions enforced server-side (`NFR-SEC-01`). |
| **Application & Domain (`Modules`)** | Orchestrate transactions (`@Transactional`), enforce invariants/state machines, emit post-commit domain events. | Feature-scoped; no cyclic module dependencies. |
| **Real-Time Gateway (`STOMP`)** | Push post-commit notifications to authorised staff and isolated table-session destinations. | Notification channel only; PostgreSQL is source of truth (`ADR-007`). |
| **Integration Adapters** | `RazorpayPaymentGateway` / `MockPaymentGateway`, `ZxIngQrGenerator`, `MediaStorage`. | Behind Java interfaces; secrets injected via env vars only. |
| **PostgreSQL Database** | Single ACID relational store for orders, snapshots, bills, Razorpay events, sessions, audit logs. | `NUMERIC(12,2)` money; partial unique indexes for active sessions (`ADR-002`, `ADR-003`). |

---

## 5. Deployment Overview (Single Restaurant Instance)
- **Dev:** Spring Boot via Maven (or Docker) + PostgreSQL in Docker Compose + `MockPaymentGateway` or Razorpay Test Mode (via public HTTPS tunnel for webhooks).
- **Production (Single Restaurant):** Reverse proxy (Nginx/Caddy with TLS 1.3) → RestoOS Java 21 JAR container → PostgreSQL container/service with persistent volume & automated backups. See [18-ENVIRONMENTS-DOCKER-AND-DEPLOYMENT-PLAN.md](./18-ENVIRONMENTS-DOCKER-AND-DEPLOYMENT-PLAN.md).

