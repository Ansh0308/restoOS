# Customer Session and QR Security — RestoOS (`Q-P2-01`, `Q-P2-05`)

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Two-Factor Table Entry Design (`ADR-004`)

Relying solely on a permanent table QR code would allow anyone with a photo of the QR to view past bills or hijack an active table. RestoOS separates **table identification** from **session authorisation** without requiring customer registration or login:

1. **Permanent Table QR (`TableQrIdentity`):** Cryptographically random 128-bit+ URL-safe token (`table_qr_identities.token_hash` stored as SHA-256). Identifies *only* the dining table; revocable/rotatable by staff (`FR-002`).
2. **Staff-Opened Dining Session (`TableSession`):** Staff taps **Open Table Session** when guests are seated. The server creates one `OPEN` `TableSession` (enforced by PostgreSQL partial unique index `uq_table_one_active_session`) and generates a single-use **6-character alphanumeric Join Code** valid for **15 minutes** (`Q-P2-05`).
   - **Regeneration:** Staff can regenerate expired or invalidated codes at any time; regenerating atomically overwrites `join_code_hash` and `join_code_expires_at`, immediately invalidating the previous unused code.

---

## 2. Why Plain SHA-256 Is Insufficient & Recommended HMAC Design (`Q-P2-05`)

- **Vulnerability of Plain SHA-256:** A 6-character alphanumeric code (e.g., excluding ambiguous `0/O/1/I`, ~32^6 ≈ 1.07×10^9 combinations) has low entropy. If an attacker obtains a database backup or read access to `join_code_hash`, plain unsalted `SHA-256` can be brute-forced offline in seconds on commodity GPUs.
- **Recommended Design — Server-Keyed `HMAC-SHA256`:**
  - Compute `join_code_hash = HMAC-SHA256(key = JOIN_CODE_PEPPER, data = tableSessionPublicId + ":" + normalizedJoinCode)`.
  - `JOIN_CODE_PEPPER` is a 256-bit random server secret injected via environment variable (never stored in the DB or Git).
  - Binding `tableSessionPublicId` prevents cross-table rainbow attacks, and the server-side pepper makes offline brute-force infeasible even if the DB is compromised.
- **Online Brute-Force & Attempt Controls:**
  - **Rate Limiting:** Maximum **5 failed join attempts** per `TableSession` (tracked via `join_attempt_count`) and IP-based rate limiting. On the 5th failure, the unused code is locked/invalidated and staff must regenerate a new code.
  - **Single-Use Atomic Consumption:** On valid join, `join_code_used_at` is set and `CustomerSession` is atomically inserted (`uq_session_one_active_customer`) inside one PostgreSQL `@Transactional` boundary. Concurrent join attempts fail cleanly (`409 Conflict`).

---

## 3. Session Lifecycle, Refresh Resilience & Recovery

- **Join Code Expiry vs. Active Session:** Once a customer has joined, **15-minute join-code expiry does NOT terminate their active `CustomerSession`**.
- **Cookie & Refresh Resilience:** Server sets an opaque 256-bit random token in an `HttpOnly`, `Secure` (HTTPS), `SameSite=Lax` cookie (`RESTOOS_CSESSION`), storing only its SHA-256 digest (`session_token_hash`, high-entropy 256-bit token). Browser refreshes and WebSocket reconnects preserve access.
- **Anti-Hijack:** A second device scanning the QR while an `ACTIVE` `CustomerSession` exists is blocked from auto-takeover.
- **Staff-Authorised Recovery:** Authorised staff triggers **Recover Customer Session** (`API-SES-04`), which revokes the old `CustomerSession`, emits `SESSION_REVOKED` over STOMP, generates a new 15-minute single-use Join Code, and records an `AuditEvent`.
- **Session Closure:** Closing `TableSession` (only after all orders are resolved and bill is settled) revokes all customer credentials immediately.
