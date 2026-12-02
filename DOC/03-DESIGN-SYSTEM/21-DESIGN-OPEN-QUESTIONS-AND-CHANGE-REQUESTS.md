# Design Open Questions and Change Requests — RestoOS

**Document Status:** `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Owner Visual Decisions (`Q-P3-*`)

| ID | Question | Status | Outcome / Pending Action |
|---|---|---|---|
| `Q-P3-01` | **Visual Direction (`DDR-001`):** Concept A — Modern Hospitality | `RESOLVED (APPROVED)` | Approved: `#142D27`, `#16836D`, `#F7F6F2`, `#C28B48`, `#18221F`. |
| `Q-P3-02` | **Logo Artwork Sign-Off (`DDR-004`):** Concept 1 (Connected Table Monogram) | `PENDING VISUAL REVIEW` | Concept 1 is the preferred provisional direction (variants created); final artwork approval awaits owner visual inspection of SVG files. |
| `Q-P3-03` | **KDS Theme Variant (`DDR-002`):** Dark KDS (`#0F1E1A`) vs. Light KDS | `RESOLVED (APPROVED)` | Approved: **Dark KDS (`#0F1E1A`)** default (light KDS retained via shared tokens). |

## 2. Synthetic Demonstration Dataset & Pre-Production Dependencies
- **Demonstration Restaurant Identity:** **The Urban Fork — Modern Indian & Continental Kitchen** (synthetic dataset in `RESTOOS-DEMO-DATA/` generated separately—do not overwrite or auto-import before schema implementation). RestoOS remains the product brand.
- **Pre-Commercial Dependencies (`Q-PRE-01`):** Real restaurant pilot, actual GST/invoice rules, service-charge policy, privacy notice, data retention, and Razorpay QR Codes API capability check (`IMP-2.5`).
