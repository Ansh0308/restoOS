# Environments, Docker and Deployment Plan — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Local Development Strategy (Recommended)
Run **PostgreSQL 16/17 in Docker Compose** (with a persistent volume and `pg_isready` health check) while running **Spring Boot locally via Maven** (`mvn spring-boot:run`) for fast edit-compile-restart cycles, and provide an optional `app` service in Docker Compose for full-container verification. Integration tests use **Testcontainers** (`PostgreSQLContainer`) so tests run isolated from the dev DB.

## 2. Environment Variable Categories (Placeholders Only)

| Category | Placeholder Variables |
|---|---|
| **App & Regional** | `SPRING_PROFILES_ACTIVE` (`dev`, `test`, `prod`), `SERVER_PORT`, `RESTOOS_PUBLIC_BASE_URL`, `RESTOOS_DEFAULT_CURRENCY=INR`, `RESTOOS_DEFAULT_TIMEZONE=Asia/Kolkata` |
| **Database** | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` |
| **Razorpay** | `RAZORPAY_ENABLED`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` *(Test mode for dev/demo; never committed)* |
| **Sessions & Uploads** | `SESSION_COOKIE_SECURE`, `JOIN_CODE_TTL_MINUTES`, `MEDIA_UPLOAD_DIR`, `MAX_UPLOAD_SIZE_MB` |

## 3. Why `localhost` Alone Is Insufficient
1. **Customer Smartphones:** A customer scanning a printed table QR with their phone cannot reach `http://localhost:8080` on the developer's laptop. Local multi-device testing requires binding to `0.0.0.0` and setting `RESTOOS_PUBLIC_BASE_URL` to the host's LAN IP (e.g., `http://192.168.x.x:8080`) or a local HTTPS tunnel.
2. **Razorpay Webhooks:** Razorpay's cloud servers cannot push webhooks to a private `localhost` or LAN IP. Test-mode webhook verification requires a public HTTPS URL (e.g., an allowed HTTPS tunnel such as zrok in dev, or a TLS-terminated reverse proxy in staging/production).

