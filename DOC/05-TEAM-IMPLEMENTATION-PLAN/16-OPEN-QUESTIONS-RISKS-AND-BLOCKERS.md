# Open Questions, Risks and Blockers — Phase 05

**Document Status:** `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| ID | Type | Description | Mitigation / Action | Blocking? |
|---|---|---|---|---|
| `P5-BLK-01` | Local Env | Docker Desktop daemon is stopped & JDK 1.8 is ahead of JDK 21 on PATH. | Start Docker Desktop; `mvnw` uses `JAVA_HOME`, and owner should prioritise JDK 21 on PATH (`04-MANUAL-INSTALLATION-GUIDE.md`). | Blocks `EXEC-01` execution only |
| `P5-DEP-01` | Design (`Q-P3-02`) | Logo Concept 1 final artwork review pending. | Non-blocking for `EXEC-01`–`02` backend; lock SVG before final UI polish. | Non-blocking |
| `P5-DEP-02` | External (`Q-P2-02`) | Razorpay account QR Codes API capability vs. Orders/Checkout fallback. | Verified in `T-05.1` (`EXEC-05`); `MockPaymentGateway` unblocks `EXEC-01`–`04`. | Blocks `T-05.1` only |
| `P5-RISK-01` | Coordination | Merge conflicts on `pom.xml`, `application.yml`, or Flyway `V#` numbers. | Enforced sequential `V1`–`V12` ownership (`08-SHARED-FILES-AND-MIGRATION-COORDINATION.md`). | Mitigated |
| `P5-DEP-03` | Commercial (`Q-PRE-01`) | Real pilot, GST/invoice rules, privacy notice, retention policy. | Pre-commercial launch gate only. | Non-blocking for MVP |

