# Brand Audit and Visual Direction — RestoOS

**Document Status:** `APPROVED` *(Concept A approved by Owner `Q-P3-01`)*  
**Last Updated:** 2026-12-02  

---

## 1. Existing Brand Asset Audit
- **Confirmed:** Product name (`RestoOS`), tagline (*"The Operating System for Modern Restaurants"*).
- **Missing (`RESTAURANT CONTENT REQUIRED`):** Final RestoOS logo, approved colour palette, approved typography, restaurant-supplied logo, and genuine restaurant food photography.

---

## 2. Three Differentiated Visual Concepts

| Dimension | Concept A — **Modern Hospitality** *(RECOMMENDED)* | Concept B — **Contemporary Restaurant SaaS** | Concept C — **Warm Culinary Technology** |
|---|---|---|---|
| **Personality** | Calm, refined, trustworthy hospitality + crisp operational clarity | Crisp, analytical, enterprise-SaaS precision | Editorial, artisanal, warm dining-room feel |
| **Colour Direction** | Primary Deep Forest `#142D27`, Accent Emerald `#16836D`, Warm Ivory `#F7F6F2`, Card `#FFFFFF`, Muted Brass `#C28B48`, Text `#18221F` | Primary Ink Slate `#0F172A`, Accent Teal `#0D9488`, Surface `#F8FAFC`, Card `#FFFFFF`, Text `#0F172A` | Primary Charcoal `#231F1E`, Accent Terracotta `#B85032`, Warm Cream `#FAF7F2`, Card `#FFFFFF`, Text `#231F1E` |
| **Typography** | `Plus Jakarta Sans` (headings/UI) + `Inter` (body/tables, tabular-nums) | `Inter` (all UI) + `JetBrains Mono` (order/bill IDs) | `Fraunces` (customer display) + `DM Sans` (operational UI) |
| **Logo Direction** | Geometric split-plate + connected node monogram in Deep Forest & Brass | Minimalist grid-bracket `R` wordmark | Rounded cloche-arc monogram in Charcoal & Terracotta |
| **Customer Screen** | Warm ivory canvas lets food photography pop; forest/emerald CTAs feel welcoming, never clinical | Clean white SaaS cards; feels slightly transactional/corporate for dining | Very editorial/foodie, though terracotta risks clashing with `WARNING`/`DANGER` food alerts |
| **Kitchen (KDS)** | High-contrast dark-slate KDS option (`#0F1E1A` surface, `#F7F6F2` text) or crisp ivory with bold status bars | High-contrast slate/white; strong table readability | Warm cream may feel too soft under bright kitchen pass lights |
| **Waiter & Owner** | Calm emerald/forest sidebar & crisp white tables; brass reserved strictly for subtle highlights | Classic SaaS dashboard; strong hierarchy but less hospitality warmth | Editorial serif headings look out of place in dense ERP financial tables |
| **Accessibility** | `#142D27` on `#F7F6F2` = **13.5:1**; `#FFFFFF` on `#142D27` = **14.5:1**; `#FFFFFF` on `#16836D` = **4.6:1** (AA pass) | `#0F172A` on `#F8FAFC` = **17.1:1** (very high) | Terracotta `#B85032` on `#FAF7F2` = ~4.8:1, but too close to semantic danger red |
| **Advantages** | Distinctive from generic Bootstrap/AI blue-purple; unifies warm dining + serious ERP; semantic red/amber stay unambiguous | Easiest to theme on Bootstrap 5; neutral across any cuisine | Strongest restaurant magazine feel for customer menu |
| **Disadvantages** | Requires careful dark-green contrast tuning on KDS | Can feel generic/cold on customer mobile menu | Serif display font adds weight and weakens ERP table density |
| **Bootstrap/Thymeleaf Fit** | Excellent — maps cleanly to CSS custom properties overriding `--bs-primary` | Excellent | Moderate (two font families + serif sizing) |

---

## 3. Transparent Decision Matrix (1–5 Scale)

| Criterion (Weight) | Concept A: Modern Hospitality | Concept B: Contemporary SaaS | Concept C: Warm Culinary |
|---|---|---|---|
| Hospitality Fit (25%) | **5** | 3 | **5** |
| Enterprise / ERP Usability (25%) | **5** | **5** | 3 |
| Accessibility & Status Clarity (20%) | **5** | **5** | 3 |
| Visual Distinctiveness (15%) | **5** | 3 | 4 |
| Bootstrap / Thymeleaf Maintainability (15%) | **5** | **5** | 4 |
| **Weighted Score** | **5.00** | **4.10** | **3.85** |

**Approved Direction (`DDR-001` / `Q-P3-01`):** **Concept A — Modern Hospitality** (`#142D27`, `#16836D`, `#F7F6F2`, `#C28B48`, `#18221F`) is **APPROVED** as the RestoOS visual foundation.

