# Imagery, Iconography and Asset Guidelines — RestoOS

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Food Photography (`RESTAURANT CONTENT REQUIRED`)
- **Aspect Ratios:** `4:3` (`object-fit: cover`) on menu cards (`CUS-02`), `16:10` on item detail (`CUS-03`).
- **Formats & Compression:** Owner uploads JPEG/PNG/WebP (max size enforced server-side, e.g., 2–5 MB); serve optimised WebP/JPEG with `loading="lazy"` and explicit width/height to prevent layout shift (CLS).
- **Missing Image Fallback:** Clean neutral `#EFECE4` SVG dish-plate placeholder—never broken-image icons.
- **Ownership:** Real restaurant food photos must be supplied by the restaurant owner; any demo imagery must be explicitly labelled `[ILLUSTRATIVE DEMO]`.

## 2. Iconography (`DDR-010`)
- **Selected Library:** **Bootstrap Icons** (MIT licence, inline/sprite SVG—zero emoji icons).
- **Rule:** Critical operational buttons (`Accept`, `Reject`, `Collect`, `Mark Served`, `Call Waiter`, `Refund`) must pair icons with explicit text labels (no ambiguous icon-only primary actions).

## 3. Asset Register

| Asset ID | Type | Screen | Path | Source & Status |
|---|---|---|---|---|
| `AST-01`–`03` | RestoOS SVG Logo Concepts | All Headers / Login | `ASSETS/LOGO-CONCEPTS/logo-concept-*.svg` | Original Phase 03 SVGs (`PROPOSED`) |
| `AST-04` | Restaurant Logo | `CUS-01`, `02`, `OWN-20` | *(Pending)* | `RESTAURANT CONTENT REQUIRED` |
| `AST-05` | Food Photography | `CUS-02`, `CUS-03`, `OWN-04` | *(Pending)* | `RESTAURANT CONTENT REQUIRED` |

