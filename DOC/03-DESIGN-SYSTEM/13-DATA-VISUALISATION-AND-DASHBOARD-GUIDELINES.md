# Data Visualisation and Dashboard Guidelines — RestoOS

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Library:** Chart.js 4.x (`DEC-006`)  
**Last Updated:** 2026-12-02  

---

## 1. Chart Mapping & Purpose
Charts must answer specific owner questions—no decorative gauges or unexplained percentages. All demo data must be labelled `[FICTIONAL DEMO DATA]`.

| Chart | Chart.js Type | Metric Source | Accessibility & States |
|---|---|---|---|
| **Sales Over Time** | Line Chart (`#142D27` line, subtle `#16836D` fill) | `RPT-02` / `RPT-03` | Clear `₹` Y-axis, IST date X-axis, hover tooltip, screen-reader summary table/caption. |
| **Top Ordered Items** | Horizontal Bar Chart | `RPT-08` | Ranked by quantity or `₹` revenue (toggleable). |
| **Peak Ordering Hours** | Vertical Bar Chart | `RPT-10` | 24h/operating-hour buckets in `Asia/Kolkata`. |
| **Payment Method Breakdown** | Donut Chart | `RPT-13` | Distinct hues + percentage/amount legend (`Razorpay`, `Cash`, `Card Terminal`). |
| **Category Performance** | Bar Chart | `RPT-09` | Category `₹` revenue comparison. |
| **Prep & Service Timing** | Grouped Bar Chart | `RPT-11`, `RPT-12` | Clearly states definition (`ACCEPTED → READY`, `READY → SERVED`). |

- **States:** Skeleton loader while fetching JSON; clear empty state (*"No verified orders in selected date range"*); retry button on fetch error.

