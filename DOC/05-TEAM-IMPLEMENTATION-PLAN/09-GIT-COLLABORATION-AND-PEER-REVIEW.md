# Git Collaboration and Peer Review — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Branch & PR Policy
- **Branches:** One `main` branch + short-lived task-specific feature branches: `feat/<dev>/<task-id>-<slug>` (e.g., `feat/ansh/t-02-3-dining-session`, `feat/bhavin/t-04-2-kds-waiter`, `feat/trith/t-05-1-razorpay`).
- **Workflow:** Pull latest `main` → create feature branch → edit only owned files → run `./mvnw test` → review diff → commit → open PR → peer review → merge in phase order.
- **Prohibited:** `git push --force`, `git reset --hard`, `git add .` (never stage `.env` or `RESTOOS-DEMO-DATA/`), merging failing tests, or self-merging without review.

## 2. Three-Way Peer Review Rotation
- **Standard Rotation:** **Ansh** reviews **Bhavin** · **Bhavin** reviews **Trith** · **Trith** reviews **Ansh**.
- **High-Risk Extra Check:** Security (`T-02.3`, `T-04.1`) and Razorpay/Financial (`T-03.3`, `T-05.1`) PRs require the Integration Coordinator to verify gate tests before merge.
- **Branch Protection (Manual GitHub Setup Note):** Recommend requiring PRs + 1 approval + status checks on `main` in GitHub Settings (do not claim configured unless enabled on GitHub).

