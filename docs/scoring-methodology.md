# WebLens Scoring Methodology

WebLens evaluates every website across four weighted quality dimensions and assigns transparent, reproducible scores in the range `0.0 – 100.0`.

## Category Weights

| Category | Weight | Focus Areas |
| :--- | :---: | :--- |
| **Performance** | `30%` | Response latency, HTML size, external resource count, render-blocking head scripts, compression & cache headers |
| **Accessibility** | `30%` | Image `alt` attributes, `h1` & heading hierarchy, form `<label>` associations, `<html lang>`, `<title>` |
| **Usability** | `25%` | Empty/dead links, descriptive button labels, mobile `viewport` meta tag, meta description & favicon |
| **Security** | `15%` | HTTPS transport, HSTS, CSP, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, mixed content |

## Severity Penalty Model

Each discovered issue (`Finding`) carries a severity penalty:

| Severity | Penalty | Meaning |
| :--- | :---: | :--- |
| `CRITICAL` | `-10` | Fundamental defect (e.g., no HTTPS, missing mobile viewport, >3s TTFB) |
| `HIGH` | `-7` | Significant quality/security gap (e.g., missing CSP/HSTS, unlabeled inputs, missing `<h1>`) |
| `MEDIUM` | `-4` | Moderate degradation (e.g., skipped heading levels, render-blocking scripts, dead links) |
| `LOW` | `-1` | Best-practice improvement (e.g., missing `Referrer-Policy`, missing favicon) |

## Category & Overall Score Calculation

1. **Category Score**
   $$\text{rawScore} = \max(0, 100 - \sum_{f \in \text{findings}} \text{penalty}(f))$$
   $$\text{coverageRatio} = \min\left(1, \frac{\text{evaluatedChecks}}{\text{totalChecks}}\right)$$
   $$\text{categoryScore} = \text{rawScore} \times \text{coverageRatio}$$
   Uncheckable properties (e.g., missing DOM or headers) are never credited as passing.

2. **Overall Score**
   $$\text{overallScore} = \sum_{c \in \text{Categories}} \text{categoryScore}(c) \times \text{weight}(c)$$
   Rounded to 1 decimal place (`HALF_UP`).
