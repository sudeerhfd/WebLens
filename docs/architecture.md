# WebLens Architecture

WebLens follows a **Layered Architecture** pattern so HTTP transport, business orchestration, HTML analysis, scoring logic, and persistence remain cleanly separated and independently testable.

## Layered Architecture Diagram

```mermaid
flowchart TD
    UI["Presentation Layer<br/>Thymeleaf · HTML5 · CSS3 · JS Canvas"]
    CTRL["Controller Layer<br/>DashboardController (MVC) · AnalysisController (REST)"]
    SVC["Service Layer<br/>AnalysisService · ScoringService · WebsiteFetchService"]
    ANL["Analyzer Strategy Layer<br/>PerformanceAnalyzer · AccessibilityAnalyzer · UsabilityAnalyzer · SecurityAnalyzer"]
    REPO["Repository Layer<br/>Spring Data JPA (Analysis, Finding, CategoryScore)"]
    DB["Database<br/>H2 (Default Dev) / PostgreSQL (Prod & Docker)"]

    UI --> CTRL
    CTRL --> SVC
    SVC --> ANL
    SVC --> REPO
    REPO --> DB
```

## Database ER Diagram

```mermaid
erDiagram
    ANALYSES {
        bigint id PK
        varchar website_url
        decimal overall_score
        bigint response_time_ms
        bigint html_size_bytes
        int http_status_code
        timestamp created_at
        varchar status
        varchar error_message
    }

    FINDINGS {
        bigint id PK
        bigint analysis_id FK
        varchar category
        varchar severity
        varchar title
        text description
        text recommendation
    }

    CATEGORY_SCORES {
        bigint id PK
        bigint analysis_id FK
        varchar category
        decimal score
        int finding_count
    }

    ANALYSES ||--o{ FINDINGS : "1:N"
    ANALYSES ||--o{ CATEGORY_SCORES : "1:N"
```

## Safe URL Access Layer (SSRF Prevention)

`WebsiteFetchService` enforces multiple safeguards before opening an outbound connection:
1. Only `http` and `https` schemes are accepted.
2. Hostnames are resolved via DNS and checked against loopback (`127.0.0.0/8`, `::1`), private RFC-1918 (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`), link-local (`169.254.0.0/16`), carrier-grade NAT (`100.64.0.0/10`), and multicast ranges.
3. Redirects are followed manually (up to 5 hops) so every redirect target is re-validated against SSRF rules.
4. Response payload size is capped (`5 MB` by default).
