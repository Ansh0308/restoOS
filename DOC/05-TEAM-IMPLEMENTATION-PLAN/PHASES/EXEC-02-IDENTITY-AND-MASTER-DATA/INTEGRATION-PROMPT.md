# Integration Coordinator Prompt — `EXEC-02` (`GATE-02-MASTER-SESSION`)

- **Coordinator:** Ansh | **Reviewers:** Bhavin, Trith.
- **Checklist:** Verify `T-02.1` (`V2`), `T-02.2` (`V3`), `T-02.3` (`V4`) merge in exact Flyway order. Replace `FakeMenuReadService` in customer menu integration with Bhavin's `menu` module. Run `./mvnw clean test` against Testcontainers PostgreSQL 16. Verify RBAC, ZXing QR + HMAC join code + 1-customer lock end-to-end. Update `PROGRESS/INTEGRATION-PROGRESS.md`. **Stop before `EXEC-03`.**

