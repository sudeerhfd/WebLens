# WebLens – Intelligent Website Quality Analysis Platform

WebLens is a full-stack **Java 21 & Spring Boot 3** web application that audits websites across **Performance**, **Accessibility**, **Usability**, and **Security**, computes an explainable weighted quality score, classifies findings by severity, and stores historical analyses for side-by-side comparison.

## Tech Stack

- **Language & Runtime:** Java 21
- **Backend:** Spring Boot 3.5, Spring Web, Spring Data JPA, Spring Validation
- **Frontend:** Thymeleaf, HTML5, CSS3, Vanilla JavaScript (SVG radial gauges & Canvas charts)
- **HTML Parsing:** Jsoup
- **Database:** H2 (zero-setup default dev profile) & PostgreSQL 16 (`postgres` profile / Docker)
- **API Docs:** OpenAPI / Swagger UI (`springdoc-openapi`)
- **Testing:** JUnit 5, Mockito, MockMvc
- **DevOps:** Docker, Docker Compose, GitHub Actions CI

## Features

- **Automated 4-Category Website Audit:** Evaluates latency, payload size, external assets, `alt` tags, heading hierarchy, form labels, mobile viewport, broken links/buttons, HTTPS, and HTTP security headers.
- **SSRF-Protected Fetch Layer:** Blocks localhost, loopback, link-local, and private network targets across initial requests and HTTP redirects.
- **Explainable Scoring Engine:** Weighted category scoring (`30%` Performance, `30%` Accessibility, `25%` Usability, `15%` Security) with severity penalties (`CRITICAL -10`, `HIGH -7`, `MEDIUM -4`, `LOW -1`).
- **Interactive Dashboard:** Score gauges, category bar charts, filterable findings with actionable recommendations, searchable history, and two-analysis comparison with score deltas.
- **REST API & Swagger UI:** Clean JSON endpoints documented at `/swagger-ui.html`.

## Getting Started

### Option 1: Run Locally with Default H2 Database (Zero Setup)

```bash
mvn spring-boot:run
```

Open:
- **Web UI:** `http://localhost:8080`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **H2 Console:** `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:weblensdb`)

### Option 2: Run with PostgreSQL & Docker Compose

```bash
docker compose up --build
```

Or run the Spring Boot app locally against an existing PostgreSQL instance:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

## REST API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/analyses` | Start a new analysis (`{"url": "https://example.com"}`) |
| `GET` | `/api/analyses` | List analysis history (optional `?query=`) |
| `GET` | `/api/analyses/{id}` | Get full analysis details and findings |
| `GET` | `/api/analyses/{id}/findings` | List findings (optional `?category=` & `?severity=`) |
| `GET` | `/api/analyses/compare?firstId=1&secondId=2` | Compare two analyses |
| `DELETE` | `/api/analyses/{id}` | Delete an analysis |

## Running Tests

```bash
mvn test
```

## Documentation

- [System & Database Architecture](docs/architecture.md)
- [Scoring Methodology](docs/scoring-methodology.md)
