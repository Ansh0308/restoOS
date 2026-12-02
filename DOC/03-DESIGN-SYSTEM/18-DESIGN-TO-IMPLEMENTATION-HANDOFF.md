# Design-to-Implementation Handoff — RestoOS (`DDR-014`)

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Target Stack:** Java 21 + Spring Boot 3.5.x + Thymeleaf + Bootstrap 5.3.x + Vanilla JS + STOMP + Chart.js 4.x  
**Last Updated:** 2026-12-02  

---

## 1. Conceptual Frontend Structure (Documentation Plan Only — Not Scaffolded)

```text
src/main/resources/
├── templates/
│   ├── layouts/        # base-customer.html, base-kds.html, base-waiter.html, base-admin.html
│   ├── fragments/      # header, sidebar, status-badge, modal, connectivity-banner, pagination
│   ├── customer/       # cus-01-join.html .. cus-11-error.html
│   ├── kds/            # kit-02-queue.html .. kit-08-board.html
│   ├── waiter/         # wtr-01-overview.html .. wtr-07-sessions.html
│   └── admin/          # own-01-dashboard.html .. own-20-receipt-print.html
└── static/
    ├── css/            # tokens.css (from 04-DESIGN-TOKENS.json), bootstrap-overrides.css, base.css, kds.css, print.css
    ├── js/             # stomp-client.js (reconnect + HTTP resync), customer-cart.js, kds-board.js, waiter-floor.js, owner-charts.js
    └── icons/          # Bootstrap Icons SVG sprite
```

- **CSS Custom Properties:** Translate `04-DESIGN-TOKENS.json` directly into `:root` CSS variables and override Bootstrap 5 `--bs-primary`, `--bs-body-bg`, `--bs-body-color` without a Node/Sass build pipeline if desired.
- **Modular JS:** Separate lightweight ES modules per role surface (`customer`, `kds`, `waiter`, `owner`)—no single monolithic JS file and no React/Vue/Angular SPA.

