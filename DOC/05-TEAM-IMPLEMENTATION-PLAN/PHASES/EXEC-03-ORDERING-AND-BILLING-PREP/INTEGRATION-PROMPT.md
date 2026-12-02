# Integration Coordinator Prompt — `EXEC-03` (`GATE-03-ORDERING`)

- **Coordinator:** Bhavin | **Reviewers:** Ansh, Trith.
- **Checklist:** Merge `V5` (`T-03.1`), `V6` (`T-03.2`), `V7` (`T-03.3`) in order. Wire `billing` directly to `ordering`'s `Order` snapshots (replacing `FakeBillingOrderReader`). Run `./mvnw clean test` against Testcontainers PG 16. Verify Stage 1 exit condition: QR → Join → Menu → Order persisted in PG 16 → Combined Bill calculated. Update `PROGRESS/INTEGRATION-PROGRESS.md`. **Stop before `EXEC-04`.**

