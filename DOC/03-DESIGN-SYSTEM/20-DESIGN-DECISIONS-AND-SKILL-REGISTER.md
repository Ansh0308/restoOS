# Design Decisions and Skill Register — RestoOS

**Document Status:** `PROPOSED` — `OWNER APPROVAL REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Design Decision Register (`DDR-001` – `DDR-014`)

| ID | Topic | Status | Proposed Decision | Alternatives | Rationale & Implications |
|---|---|---|---|---|---|
| `DDR-001` | **Visual Direction** | `APPROVED` (`Q-P3-01`) | **Concept A — Modern Hospitality** (`#142D27`, `#16836D`, `#F7F6F2`, `#C28B48`, `#18221F`) | Concept B (SaaS), Concept C (Culinary) | Approved by owner; avoids generic AI blue/purple and preserves red/amber for operational alerts. |
| `DDR-002` | **Colour System & KDS Theme** | `APPROVED` (`Q-P3-03`) | Semantic tokens in `04-DESIGN-TOKENS.json` + **Dark KDS (`#0F1E1A`)** default (light KDS via tokens) | Light-only KDS | High contrast (`15.91:1`) for busy kitchens; `#C28B48` restricted from small text on white; `#6B7B75` added for `>=3:1` input borders. |
| `DDR-003` | **Typography** | `APPROVED` | `Plus Jakarta Sans` + `Inter` (`tabular-nums`) + `JetBrains Mono` (IDs only) + system fallbacks | System-only, Serif display | Self-hosted WOFF2 preferred at `IMP-1.1` (no external font dependency). |
| `DDR-004` | **Logo Direction** | `PROVISIONAL` (`Q-P3-02`) | **Concept 1 (Connected Table Monogram)** + dark-bg, monochrome & 32×32 favicon variants | Cloche (`2`), Wordmark (`3`) | Preferred direction; final artwork approval pending owner visual review of SVG assets. |
| `DDR-005` | **Responsive Navigation** | `PROPOSED` | Role-tailored nav (`06-LAYOUT-GRID-AND-RESPONSIVE-RULES.md`) | Unified sidebar everywhere | Mobile bottom bar for customers; collapsible sidebar for owners; zero clutter on KDS. |
| `DDR-006` | **Customer Menu Layout** | `PROPOSED` | Sticky header + category pills + 4:3 food cards + sticky cart bar (`CUS-02`) | Data table menu | Hospitality-first mobile UX without fake promos/reviews. |
| `DDR-007` | **Kitchen Board Layout** | `PROPOSED` | 3-column ticket grid (`Incoming`/`Preparing`/`Ready`) + 48px buttons (`KIT-02`, `03`) | Drag-and-drop Kanban | Button-driven actions prevent touch errors in busy kitchens. |
| `DDR-008` | **Waiter Task Layout** | `PROPOSED` | Table-grouped generalised dashboard + `Ready to Collect` + `My Claims` (`WTR-01`–`04`) | Assigned-table tabs | Enforces `Q-008` generalised dashboard & `Q-P2-06` mandatory claims. |
| `DDR-009` | **Owner Dashboard** | `PROPOSED` | 4-card KPI row + Chart.js trends + searchable management tables (`OWN-01`) | Card grids for everything | High-density ERP usability. |
| `DDR-010` | **Icon System** | `APPROVED` | **Bootstrap Icons** (MIT, inline/sprite SVG) with visible text labels | Emoji icons, FontAwesome | Zero emoji icons; crisp, uniform stroke weight. |
| `DDR-011` | **Motion** | `PROPOSED` | Restrained `120ms`/`200ms` transitions + `prefers-reduced-motion` | Heavy animations | Operational speed first. |
| `DDR-012` | **Notifications** | `PROPOSED` | STOMP non-disruptive toasts + optional sound toggle + reconnect banner | Full-page reloads | Respects browser autoplay rules. |
| `DDR-013` | **Accessibility** | `PROPOSED` | WCAG 2.2 AA target, >=44/48px targets, non-colour status cues | Best-effort | Real AT testing deferred to Phase 4 implementation. |
| `DDR-014` | **Frontend Handoff** | `PROPOSED` | Thymeleaf fragments + CSS custom properties + Bootstrap 5.3 + modular JS | Separate SPA | Aligns with `ADR-001`. |

---

## 2. Design Skills & Tooling Register

| Tool / Skill | Availability & Source | How Used | Adopted / Rejected |
|---|---|---|---|
| **UI/UX Pro Max** | Available (`C:\Users\USER\.gemini\config\skills\ui-ux-pro-max\SKILL.md`) | Queried `--design-system` for restaurant/ERP | **Adopted:** WCAG 4.5:1 contrast, 44px touch targets, SVG icons, `prefers-reduced-motion`. **Rejected:** `#DC2626` red primary (reserved for Danger/Rejected). |
| **Frontend Design** | Available (`C:\Users\USER\.gemini\config\skills\frontend-design\SKILL.md`) | Guided typography restraint, plain active copy, avoiding generic AI chrome | **Adopted** across `02`, `05`, `07`–`11`. |
| **Accessibility Review** | Available (`C:\Users\USER\.gemini\config\skills\accessibility-review\SKILL.md`) | Guided WCAG 2.2 AA dimensions & contrast table | **Adopted** in `15-ACCESSIBILITY-DESIGN-CHECKLIST.md`. |
| **Figma / Browser Visual Render** | Not connected / No live HTML app | Used editable SVG mockups (`ASSETS/`) instead | Limitation documented in `17-PROTOTYPE-AND-USABILITY-REVIEW.md`. |

