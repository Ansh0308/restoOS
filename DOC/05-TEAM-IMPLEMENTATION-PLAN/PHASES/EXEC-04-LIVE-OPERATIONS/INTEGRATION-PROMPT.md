# Integration Coordinator Prompt — `EXEC-04` (`GATE-04-LIVE-OPS`)

- **Coordinator:** Trith | **Reviewers:** Ansh, Bhavin.
- **Checklist:** Merge `T-04.1`, `T-04.2` (`V8`), `T-04.3`. Replace `SyntheticOrderFixtureSource` with real `ordering` module. Run `./mvnw clean test` against Testcontainers PG 16. Verify full real-time STOMP flow: Customer order → Dark KDS accept/item ready → Waiter claim/serve → Customer live tracking + Call Waiter. Update `PROGRESS/INTEGRATION-PROGRESS.md`. **Stop before `EXEC-05`.**

