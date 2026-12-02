# Security Architecture and Threat Model — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Methodology:** STRIDE Threat Model  
**Last Updated:** 2026-12-02  

---

## 1. Trust Boundaries & Assets
- **Assets:** Customer ordering sessions, `Order` snapshots, `Bill` totals, Razorpay transactions/webhooks, staff credentials, audit logs, PostgreSQL database.
- **Trust Boundaries:** (1) Untrusted Public Internet / Customer Mobile Browser ↔ Spring Security & `CustomerSessionFilter`; (2) Authenticated Staff Browser ↔ RBAC Method/URL Guards; (3) Razorpay Cloud ↔ Raw-Body HMAC Webhook Endpoint; (4) Application Server ↔ PostgreSQL.

---

## 2. STRIDE Threat Matrix & Controls

| Threat (STRIDE) | Scenario | Impact | Mitigation & Verification |
|---|---|---|---|
| **Spoofing** | Second customer scans QR to hijack Table 05; attacker brute-forces 6-char join code or spoofs Razorpay webhook. | Fraudulent orders / unpaid bill marked `PAID`. | Server-keyed `HMAC-SHA256` join code (15m TTL, single-use, max 5 attempts) + partial UQ lock (`ADR-004`); raw-body `X-Razorpay-Signature` HMAC verification (`SUP-PAY-001`). |
| **Tampering** | Customer modifies cart item price or bill total in browser DevTools. | Undercharged orders/bills. | Server ignores client prices; recalculates from DB `MenuItem` + snapshots (`FR-006`, `FR-017`); `bill_version` lock (`ADR-009`). |
| **Repudiation** | Waiter or cashier denies marking order `SERVED`, issuing refund, or recording cash. | Financial/operational disputes. | Individual staff accounts (`DEC-015`), `OrderStatusEvent`, and immutable `AuditEvent` with actor, timestamp, reason (`FR-026`). |
| **Information Disclosure** | New diner sees previous party's orders; Razorpay keys leaked in logs/Git; waiter views owner profit. | Privacy/financial breach. | `TableSession` closure invalidates cookies; env-var secrets only + log redaction; strict server-side RBAC + STOMP topic isolation. |
| **Denial of Service** | Customer spams "Call Waiter" or "Place Order" / brute-forces join code. | KDS/Waiter alert flood; duplicate orders. | Rate limiting on join/order/call endpoints; `Idempotency-Key` unique constraint (`SUP-ORD-001`). |
| **Elevation of Privilege** | Kitchen staff calls `/api/waiter/.../served` or `/api/staff/bills/.../cash-payment`. | Invalid order/financial state. | Spring Security `@PreAuthorize` + URL rules enforced server-side on every endpoint and STOMP channel. |

---

## 3. Application & Operational Security Controls
- **Passwords & Cookies:** `BCryptPasswordEncoder` (strength 12+) for staff; `HttpOnly`, `Secure`, `SameSite=Lax` cookies; CSRF enabled on all state-changing browser routes (disabled *only* on `/api/webhooks/razorpay` which authenticates via HMAC signature).
- **Injection & XSS:** Parameterised Spring Data JPA queries (no string-concatenated SQL), Bean Validation (`@Valid`), Thymeleaf auto-escaping (`th:text`), CSP/security headers (`X-Content-Type-Options`, `X-Frame-Options`).
- **Uploads:** Menu images validated by size, magic bytes/MIME (`image/png`, `image/jpeg`, `image/webp`), and stored with generated UUID filenames outside executable paths.
- **Secrets:** `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`, and DB credentials injected via environment variables only; `.env` git-ignored.

