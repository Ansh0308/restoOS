# Accessibility Design Checklist — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Target Standard:** WCAG 2.2 Level AA *(Token math verified; browser, keyboard & assistive-technology testing deferred to implementation)*  
**Last Updated:** 2026-12-02  

---

## 1. Exact Calculated Contrast Ratios (`04-DESIGN-TOKENS.json`)

| Element / Pair | Foreground | Background | Exact Ratio | WCAG 2.2 AA Target | Status |
|---|---|---|---|---|---|
| **Primary text on Warm Ivory** | `#18221F` | `#F7F6F2` | **15.08:1** | >= 4.5:1 | Pass |
| **Primary text on Card White** | `#18221F` | `#FFFFFF` | **16.31:1** | >= 4.5:1 | Pass |
| **Secondary text on Warm Ivory** | `#43534E` | `#F7F6F2` | **7.51:1** | >= 4.5:1 | Pass |
| **Muted text on Warm Ivory / White** | `#5E6E68` | `#F7F6F2` / `#FFFFFF` | **4.97:1** / **5.38:1** | >= 4.5:1 | Pass |
| **Primary Button** | `#FFFFFF` | `#142D27` | **14.64:1** | >= 4.5:1 | Pass |
| **Accent Button** | `#FFFFFF` | `#16836D` | **4.67:1** | >= 4.5:1 | Pass |
| **Secondary Brass Button** | `#18221F` | `#C28B48` | **5.50:1** | >= 4.5:1 | Pass |
| **Brass on White (Restricted)** | `#C28B48` | `#FFFFFF` | **2.97:1** | >= 4.5:1 text / 3:1 UI | **Prohibited for text/controls**; decorative accents only |
| **Form Input Border (Fixed)** | `#6B7B75` | `#FFFFFF` / `#F7F6F2` | **4.45:1** / **4.11:1** | >= 3.0:1 (SC 1.4.11) | Pass *(upgraded from `#DCD7CB` 1.33:1)* |
| **Focus Ring** | `#16836D` | `#F7F6F2` | **4.31:1** | >= 3.0:1 (SC 2.4.7) | Pass |
| **Disabled State** | `#8A9692` | `#E5E2D9` | **2.36:1** | Exempt (inactive UI) | Exempt under WCAG 1.4.3 |
| **`PLACED` Badge** | `#075985` | `#E0F2FE` | **6.59:1** | >= 4.5:1 | Pass |
| **`ACCEPTED` Badge** | `#3730A3` | `#EEF2FF` | **8.88:1** | >= 4.5:1 | Pass |
| **`PREPARING` Badge** | `#854D0E` | `#FEF3C7` | **6.15:1** | >= 4.5:1 | Pass |
| **`READY` Badge** | `#0E5A47` | `#E6F4EF` | **7.21:1** | >= 4.5:1 | Pass |
| **`SERVED` Badge** | `#1F2937` | `#E5E7EB` | **11.86:1** | >= 4.5:1 | Pass |
| **`REJECTED` / Error Banner** | `#991B1B` | `#FEE2E2` | **6.80:1** | >= 4.5:1 | Pass |
| **`CANCELLED` Badge** | `#4B5563` | `#F3F4F6` | **6.87:1** | >= 4.5:1 | Pass |
| **KDS Dark Theme Primary** | `#F7F6F2` | `#0F1E1A` | **15.91:1** | >= 4.5:1 | Pass |
| **KDS Dark Theme Muted** | `#9FD5C4` | `#0F1E1A` | **10.47:1** | >= 4.5:1 | Pass |

## 2. Core WCAG 2.2 AA Rules & Verification Boundary
- **Non-Colour Status:** All order, payment, claim, and connectivity badges include text labels + Bootstrap SVG icons.
- **Touch Targets & Keyboard:** `>= 44×44px` mobile targets, `>= 48×48px` KDS controls, `2px` focus ring, modal focus trap + `Esc`, `aria-live="polite"`, and `prefers-reduced-motion`.
- **Implementation Responsibility:** Actual browser, keyboard-only, and screen-reader (NVDA/VoiceOver) testing cannot occur until HTML/Thymeleaf implementation begins.
