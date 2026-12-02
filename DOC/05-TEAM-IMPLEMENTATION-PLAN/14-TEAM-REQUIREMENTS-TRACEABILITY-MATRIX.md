# Team Requirements Traceability Matrix — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| Req ID | Feature | Stage / Phase | Task ID | Owner | Module | Gate | Planned Test |
|---|---|---|---|---|---|---|---|
| `FR-001`, `031` | `FEAT-02`, `07` | S1 / `EXEC-02`, `03` | `T-02.1`, `T-03.3` | **Trith** | `restaurant`, `billing` | `GATE-02`, `03` | `TST-CFG-001`, `BIL-002` (`NOT RUN`) |
| `FR-002` | `FEAT-03` | S1 / `EXEC-02` | `T-02.2` | **Bhavin** | `tablemanagement` | `GATE-02` | `TST-QR-001` (`NOT RUN`) |
| `FR-003`, `008`, `SUP-SEC-001`–`002` | `FEAT-04` | S1 / `EXEC-02` | `T-02.3` | **Ansh** | `dining` | `GATE-02` | `TST-SEC-002`, `003` (`NOT RUN`) |
| `FR-004`, `023` | `FEAT-03`, `04` | S1 / `EXEC-02` | `T-02.2` (admin), `T-02.3` (cust) | **Bhavin**, **Ansh** | `menu`, `dining` | `GATE-02` | `TST-MNU-001`, `002` (`NOT RUN`) |
| `FR-005`–`007`, `SUP-ORD-001` | `FEAT-05` | S1 / `EXEC-03` | `T-03.1` | **Ansh** | `ordering` | `GATE-03` | `TST-CRT-001`, `ORD-001`–`003` (`NOT RUN`) |
| `FR-009`, `016`, `SUP-OPS-001` | `FEAT-08` | S2 / `EXEC-04` | `T-04.1` | **Ansh** | `notification` | `GATE-04` | `TST-RT-001`, `002` (`NOT RUN`) |
| `FR-010`, `029` | `FEAT-09` | S2 / `EXEC-04` | `T-04.2` | **Bhavin** | `kitchen` | `GATE-04` | `TST-KDS-001`, `002` (`NOT RUN`) |
| `FR-011`, `012`, `015`, `SUP-OPS-002` | `FEAT-09` | S2 / `EXEC-04` | `T-04.2` | **Bhavin** | `service` | `GATE-04` | `TST-WTR-001`–`003`, `SR-002` (`NOT RUN`) |
| `FR-013` | `FEAT-05`, `08` | S1–2 / `EXEC-03`–`04` | `T-03.1`, `T-04.1` | **Ansh** | `ordering` | `GATE-03`, `04` | `TST-CUS-001` (`NOT RUN`) |
| `FR-014` | `FEAT-06`, `08` | S1–2 / `EXEC-03`–`04` | `T-03.2` (BE), `T-04.1` (UI) | **Bhavin**, **Ansh** | `service`, `ordering` | `GATE-03`, `04` | `TST-SR-001` (`NOT RUN`) |
| `FR-017` | `FEAT-07` | S1 / `EXEC-03` | `T-03.3` | **Trith** | `billing` | `GATE-03` | `TST-BIL-001` (`NOT RUN`) |
| `FR-018`–`021`, `028`, `SUP-PAY-001` | `FEAT-10`, `11` | S2 / `EXEC-04`–`05` | `T-04.3`, `T-05.1` | **Trith** | `payment` | `GATE-05-MVP` | `TST-PAY-001`–`005`, `REC-001` (`NOT RUN`) |
| `FR-022`, `025` | `FEAT-10`, `12` | S2 / `EXEC-04`–`05` | `T-04.3`, `T-05.2` | **Trith**, **Ansh** | `reporting` | `GATE-05-MVP` | `TST-OWN-001`, `REP-001` (`NOT RUN`) |
| `FR-024` | `FEAT-02` | S1 / `EXEC-02` | `T-02.1` | **Trith** | `identity` | `GATE-02` | `TST-SEC-001` (`NOT RUN`) |
| `FR-026` | `FEAT-01`, `06` | S1 / `EXEC-01`, `03` | `T-01.2` (core), `T-03.2` (UI) | **Ansh**, **Bhavin** | `audit` | `GATE-01`, `03` | `TST-AUD-001` (`NOT RUN`) |
| `FR-027` | `FEAT-05`, `10`, `11` | S1–2 / `EXEC-03`–`05` | `T-03.1` (pre), `T-04.3` (staff), `T-05.1` (refund) | **Ansh**, **Trith** | `ordering`, `payment` | `GATE-05-MVP` | `TST-CAN-001` (`NOT RUN`) |
| `FR-032`, `033`, `SUP-INV-001` | `FEAT-14` | S3 / `EXEC-06` | `T-06.1` | **Ansh** | `erp.inventory`, `recipes` | `GATE-06` | `TST-INV-001`, `002` (`NOT RUN`) |
| `FR-034`, `035` | `FEAT-14` | S3 / `EXEC-06` | `T-06.2` | **Bhavin** | `erp.purchasing` | `GATE-06` | `TST-INV-003`, `004` (`NOT RUN`) |
| `FR-036`, `039` | `FEAT-14` | S3 / `EXEC-06` | `T-06.3` | **Trith** | `erp.expenses`, `shifts` | `GATE-06` | `TST-SHF-001`, `EXP-001` (`NOT RUN`) |
| `FR-030`, `037`, `038`, `040` | `FEAT-15` | Post-MVP / Opt. | *(Deferred / Out of Scope)* | — | — | — | `N/A (MVP)` |
| `NFR-*`, `NFR-SEC-*` | `FEAT-13` | S1–3 / `EXEC-01`–`06` | `T-05.3` (E2E) + all | **Bhavin** + All | All | `GATE-05-MVP` | `TST-E2E-001` (`NOT RUN`) |

