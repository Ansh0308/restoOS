---
name: restoos-design-system
description: Enforce RestoOS Concept A Modern Hospitality tokens, Dark KDS, Typography, Bootstrap Icons, and WCAG 2.2 AA rules in Thymeleaf/CSS.
---

# RestoOS Design System

## When to Use
Activate when creating or modifying Thymeleaf templates, CSS, or frontend JavaScript.

## Mandatory Rules (`DOC/03-DESIGN-SYSTEM/`)
- **Tokens:** Derive CSS custom properties from `DOC/03-DESIGN-SYSTEM/04-DESIGN-TOKENS.json` (`#142D27`, `#16836D`, `#F7F6F2`, `#C28B48`, `#18221F`, `#6B7B75` inputBorder).
- **KDS Theme:** Default **Dark KDS (`#0F1E1A`)** with `>=48×48px` buttons; light surfaces elsewhere.
- **Typography & Icons:** `Plus Jakarta Sans` + `Inter` (`tabular-nums`) + system fallbacks; Bootstrap Icons SVG with visible text labels on critical actions (no emoji icons).
- **Accessibility:** Target WCAG 2.2 AA (`>=4.5:1` text, `>=44×44px` mobile targets, colour-independent badges, `prefers-reduced-motion`). No React/Vue/Angular/Tailwind.

