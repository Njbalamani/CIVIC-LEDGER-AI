<div align="center">

# CIVIC-LEDGER-AI — Technical Documentation

### Public-finance transparency, budget intelligence, and audit assurance

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg)](https://react.dev/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.115-009688.svg)](https://fastapi.tiangolo.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1.svg)](https://www.postgresql.org/)

</div>

> **Demonstration system, not an official financial record.**
> Every seeded record is synthetic. AI outputs are **review signals, not proof of fraud or
> wrongdoing**, and require human review. There is no government integration, official
> certification, production financial data, or distributed-ledger/blockchain component.

![Module interaction](docs/images/module-interaction.png)

## Contents

1. [Introduction](#1-introduction)
2. [Problem statement](#2-problem-statement)
3. [Objectives](#3-objectives)
4. [Proposed solution](#4-proposed-solution)
5. [Features](#5-features)
6. [Technology stack](#6-technology-stack)
7. [System architecture](#7-system-architecture)
8. [Frontend architecture](#8-frontend-architecture)
9. [Backend architecture](#9-backend-architecture)
10. [Database architecture](#10-database-architecture)
11. [AI/ML architecture](#11-aiml-architecture)
12. [Financial ledger architecture](#12-financial-ledger-architecture)
13. [Civic transparency workflow](#13-civic-transparency-workflow)
14. [Budget and fund tracking](#14-budget-and-fund-tracking)
15. [Financial transaction processing](#15-financial-transaction-processing)
16. [Revenue and expense management](#16-revenue-and-expense-management)
17. [Audit trail and history](#17-audit-trail-and-history)
18. [Reporting and analytics](#18-reporting-and-analytics)
19. [Modules](#19-modules)
20. [Roles and permissions](#20-roles-and-permissions)
21. [Application workflow](#21-application-workflow)
22. [Data flow](#22-data-flow)
23. [External integrations](#23-external-integrations)
24. [Database design](#24-database-design)
25. [Installation prerequisites](#25-installation-prerequisites)
26. [Environment configuration](#26-environment-configuration)
27. [Step-by-step installation](#27-step-by-step-installation)
28. [Running the application](#28-running-the-application)
29. [API documentation](#29-api-documentation)
30. [Testing](#30-testing)
31. [Deployment](#31-deployment)
32. [Security considerations](#32-security-considerations)
33. [Data validation and error handling](#33-data-validation-and-error-handling)
34. [Troubleshooting](#34-troubleshooting)
35. [Future enhancements](#35-future-enhancements)
36. [Contributing](#36-contributing)
37. [Author](#37-author)
38. [License](#38-license)

---

## 1. Introduction

CIVIC-LEDGER-AI is a full-stack, containerised public-finance platform. It records
departmental budgets, expenditure, payments, procurement, contracts, projects, audit cases,
and public reports. It adds an isolated analytics service that produces explainable review
signals for unusual spending, duplicate payments, procurement risk, project cost risk, and
budget forecasting.

The system is implemented as a **modular monolith** with a separately deployable Python
analytics service. A single React application serves both the internal dashboard and the
unauthenticated public portal. Spring Boot is the only write path and the only client of the
analytics service, which keeps financial transactions and audit history under one
transactional boundary.

The repository is organised for reproducibility: deterministic seed data, migration-owned
schema, health-checked containers, unit tests, an API smoke test, and documented
verification results.

## 2. Problem statement

Public financial oversight usually spans disconnected systems and manual reconciliation:

- Budget preparation, spending, procurement, and payments live in different tools.
- Contract and payment records are hard to match against approved budgets.
- Audit evidence is assembled after the fact without a consistent provenance trail.
- Public reporting is slow, inconsistent, and rarely carries explicit data caveats.
- Analytics findings are often unexplainable, unreviewable, or disconnected from records.

The engineering challenge is not only to store numbers, but to preserve **state, provenance,
authorisation, and reviewability** from budget approval to public disclosure.

## 3. Objectives

1. Model the budget-to-payment lifecycle with explicit state transitions.
2. Enforce role-based authorisation at the API boundary.
3. Record an audit-log entry for every material mutation.
4. Keep money arithmetic exact and comparable across modules.
5. Produce AI-assisted signals with factors, model versions, and disclaimers.
6. Keep the public view separate from internal data and unreviewed findings.
7. Provide a reproducible local deployment with tests and health checks.
8. Document limitations honestly rather than presenting synthetic results as official.

## 4. Proposed solution

| Layer | Implementation | Responsibility |
| --- | --- | --- |
| Presentation | React 18 + TypeScript + Vite | Internal dashboard, public portal, charts, forms, review controls |
| Edge | nginx in the frontend image | SPA delivery, `/api` reverse proxy, gzip, security headers |
| Application | Spring Boot 3.3.5 | Authentication, authorisation, domain rules, persistence, AI orchestration |
| Analytics | FastAPI + scikit-learn | Anomaly, duplicate, forecast, procurement, project-risk, summariser endpoints |
| Persistence | PostgreSQL 16 + Flyway | System of record, constraints, indexes, migrations |
| Extension point | Redis 7 | Provisioned for future cache/session use; not on the current critical path |
| Delivery | Docker Compose | Five services, health checks, startup ordering, host-port overrides |

The backend is the **only writer** to the database and the only caller of the AI service.
The frontend never talks to the AI service directly. This keeps authorisation, validation,
and audit logging in one layer.

## 5. Features

### Budget management

- Budgets are unique per fiscal year and department.
- Lifecycle: `DRAFT → PENDING_APPROVAL → APPROVED` or `REJECTED`, then `REVISED` or
  `CLOSED`.
- Program-level allocations cannot exceed the parent budget total and are only editable in
  `DRAFT`.
- Revision requests store previous/new amount, reason, requester, and status; approval updates
  the budget total while preserving history.

### Expenditure and payments

- Expenditures link department, fiscal year, optional allocation, vendor, and project.
- Amounts must be at least `0.01`; category, date, and references are captured.
- Payments support vendor, contract, procurement, invoice, currency, and reference fields.
- Only `PAID` payments contribute to paid totals.
- Backend duplicate-invoice corroboration groups payments by vendor and invoice number.

### Procurement

- Procurements progress through planning, tendering, award, contract, and completion.
- Tenders contain bids; bids are evaluated, shortlisted, rejected, or awarded.
- Awarding a bid updates tender/procurement state and writes an audit entry.
- Contracts carry value, status, and dates; vendor qualification is tracked separately.
- AI procurement screening highlights descriptive patterns; it does not assert collusion.

### Projects

- Projects expose approved budget, linked expenditure, utilisation, location, status,
  progress, and milestones.
- Current expenditure is aggregated from linked expenditure records.
- Completing milestones can advance progress; progress above 100 is rejected.

### Audit

- Audit cases group findings with severity, status, and optional amount at risk.
- Cases can be opened, updated, and closed; findings have their own status workflow.
- `amountAtRisk` sums unresolved findings.
- The audit log records actor, action, entity, details, IP address, and timestamp.

### AI review signals

- Spending anomalies: Isolation Forest plus robust z-score, with category context.
- Duplicate payments: repeated invoice references and near-duplicate payments.
- Procurement screening: transparent rules over competition, variance, and concentration.
- Project cost risk: logistic regression probability with contributing factors.
- Budget forecast: OLS trend over monthly spend with year-end projection.
- Narrative summary: deterministic templates over supplied aggregates.
- Alert review workflow: `OPEN`, `UNDER_REVIEW`, `CONFIRMED`, `DISMISSED`, `RESOLVED`, with
  recorded decisions and comments.

### Public transparency

- Unauthenticated portal with published budget, spend, department, project, tender, and
  report data.
- No internal identifiers, audit notes, or unreviewed AI findings are exposed.
- Every response includes a synthetic-data note where applicable.

## 6. Technology stack

| Technology | Version | Why it is used |
| --- | --- | --- |
| Java | 21 | Long-term-support runtime for the backend |
| Spring Boot | 3.3.5 | Web, security, JPA, validation, actuator |
| Spring Security + jjwt | 6.x / 0.12.6 | Stateless JWT authentication and role checks |
| Flyway | Managed by Spring Boot | Versioned schema ownership; Hibernate validates only |
| PostgreSQL | 16 | Transactional system of record with `NUMERIC(19,4)` money |
| Redis | 7 | Provisioned cache/session extension point; health-checked |
| React | 18.3 | Dashboard and public portal |
| TypeScript | 5.6 | Type-safe frontend |
| Vite | 5.4 | Development server and production build |
| React Router | 6.26 | Client-side routing and protected routes |
| Recharts | 2.13 | Charts and trend visualisation |
| Three.js | 0.169 | 3D department visualisation |
| FastAPI | 0.115.5 | Analytics HTTP API |
| scikit-learn | 1.5.2 | Isolation Forest and logistic regression |
| pandas / NumPy | 2.2 / 2.1 | Feature preparation and numeric operations |
| pytest | 8.3.3 | AI service tests |
| nginx | Alpine image | Static SPA delivery and API proxy |
| Docker Compose | v2 | Local multi-service orchestration |

Custom CSS is used instead of a component framework so the interface has no external UI
runtime dependency.

## 7. System architecture

![System architecture](docs/images/architecture.png)

```mermaid
flowchart TD
    U[Browser] --> N[nginx / React SPA]
    N -->|/api/*| B[Spring Boot backend]
    B -->|JPA / Flyway| P[(PostgreSQL 16)]
    B -->|provisioned, not critical path| R[(Redis 7)]
    B -->|REST JSON| A[FastAPI analytics service]
    A --> D[(/data model metadata and history)]
    B --> L[Audit log]
    A -->|model version, factors, disclaimer| B
```

The request path is: browser → nginx → Spring Boot → PostgreSQL, with an optional
synchronous call to FastAPI for analytics. AI failures return `409` with a clear message;
the backend never fabricates a result.

See [ARCHITECTURE.md](docs/ARCHITECTURE.md) and
[SYSTEM_DESIGN.md](docs/SYSTEM_DESIGN.md) for component and sequence detail.

### Runtime topology

| Service | Internal port | Default host port | Health check |
| --- | --- | --- | --- |
| frontend | 80 | 3000 | nginx serves the SPA |
| backend | 8080 | 8080 | `/actuator/health` |
| ai-service | 8000 | 8000 | `/health` |
| postgres | 5432 | 5432 | `pg_isready` |
| redis | 6379 | 6379 | `redis-cli ping` |

Host ports are configurable; container-to-container URLs are fixed.

## 8. Frontend architecture

```text
src/
├── pages/            route-level screens
├── components/       layout, panels, badges, charts, 3D view, state blocks
├── lib/              API client, auth context, hooks, formatting, options
├── types/            shared TypeScript contracts
├── styles/           custom CSS design system
├── App.tsx           route table
└── main.tsx          application bootstrap
```

- `ProtectedRoute` gates internal routes and redirects unauthenticated users to `/login`.
- The auth context stores the JWT and exposes login/logout plus the current profile.
- The API client attaches the bearer token and normalises error messages.
- Routes: `/login`, `/`, `/budgets`, `/departments`, `/expenditures`, `/procurement`,
  `/anomalies`, `/projects`, `/audit`, `/portal`, and a not-found route.
- Charts use Recharts; the executive page includes a Three.js department view.
- Forms capture the form element before awaiting so reset behaviour is deterministic.
- The production image builds static assets and serves them through nginx with an `/api`
  proxy, so the browser uses the same origin.

## 9. Backend architecture

```text
web/          REST controllers, role annotations, HTTP status mapping
service/      business rules, money helpers, AI orchestration, audit trail
repo/         Spring Data repositories and aggregate queries
domain/       JPA entities and enums
dto/          request/response records
security/     JWT service, filter, user details, current-user resolution
exception/    not-found, validation, access-denied, conflict, generic handlers
config/       security, CORS, seeder, Jackson, AI client settings
```

Key conventions:

- `ddl-auto=validate`; Flyway is the only schema authority.
- Controllers expose DTOs, not entities.
- Money is `BigDecimal`; time is `Instant`; enums persist as strings.
- Material mutations call the audit-trail service.
- Authorisation is declared on controllers with internal-role annotations; the `PUBLIC`
  role cannot read internal endpoints.
- Validation failures map to `400`, missing resources to `404`, state conflicts and AI
  unavailability to `409`, and unexpected failures to `500` without leaking internals.

## 10. Database architecture

PostgreSQL is the system of record. Flyway applies `V1__init.sql`; Hibernate validates the
mapping at startup. The schema contains 21 tables in seven groups:

| Group | Tables |
| --- | --- |
| Organisation | `government_department`, `fiscal_year`, `app_user` |
| Budgeting | `budget`, `budget_allocation`, `budget_revision` |
| Finance | `expenditure`, `payment`, `vendor` |
| Procurement | `procurement`, `tender`, `bid`, `contract` |
| Delivery | `public_project`, `project_milestone` |
| Assurance | `audit_case`, `audit_finding`, `anomaly_alert`, `review_decision` |
| Transparency | `public_report`, `audit_log` |

The full relationship diagram and invariants are in [DATA_MODEL.md](docs/DATA_MODEL.md).
Money is `NUMERIC(19,4)`; timestamps are `TIMESTAMPTZ`; foreign keys and uniqueness constraints
are defined in the migration.

## 11. AI/ML architecture

![AI workflow](docs/images/ai-workflow.png)

- The FastAPI service trains deterministic models at startup (seed 42) and persists registry
  metadata/metrics under `/data`.
- Models: expenditure anomaly (`isoforest-robustz-v1.2.0`), project risk
  (`logreg-project-risk-v1.1.0`), budget forecast (`ols-budget-v1.1.0`), procurement rules
  (`rules-procurement-v1.0.0`), duplicate rules (`rules-duplicate-v1.0.0`), and a template
  summariser (`template-summarizer-v1.0.0`).
- The backend sends snake_case payloads and persists returned alerts, factors, model
  versions, and decisions.
- Detection is idempotent by alert type plus expenditure or vendor; re-runs skip existing
  alerts.
- Metrics are measured on synthetic holdout data only. They are not estimates of real-world
  accuracy or fairness.

Full method, metrics, and limitations: [AI_EVALUATION.md](docs/AI_EVALUATION.md).

## 12. Financial ledger architecture

CIVIC-LEDGER-AI uses a **centralised relational ledger**, not blockchain or a distributed
ledger. The "ledger" is the transactional record of budgets, expenditures, payments,
procurement, contracts, projects, audit findings, and the append-style audit log.

- PostgreSQL transactions provide atomicity for multi-table writes.
- Budget revisions preserve previous amounts rather than overwriting history.
- Payment and expenditure records retain references needed for reconciliation.
- Audit-log entries preserve actor, action, entity, details, IP, and timestamp.
- AI alerts never alter financial records; they are linked observations with review
  decisions.
- There is no cryptocurrency, smart contract, consensus mechanism, or token.

This design prioritises explainability and auditability over distributed trust claims.

## 13. Civic transparency workflow

1. Finance users create and approve budgets and allocations.
2. Departments record expenditures and payments against approved budgets.
3. Procurement officers run tenders, evaluate bids, award, and manage contracts.
4. Project owners update milestones and progress.
5. Auditors open cases, record findings, and review AI signals.
6. Published aggregates and documents are exposed through the public portal.
7. Public users access the portal without credentials; internal endpoints remain denied.

The public contract is read-only and intentionally narrow. It does not expose audit notes,
alerts, user data, or internal identifiers.

## 14. Budget and fund tracking

- A department receives one budget per fiscal year, broken into program allocations.
- Spending aggregates compare recorded expenditure with approved budget totals.
- Utilisation is `expenditure / budget × 100`, rounded half-up to two decimals.
- Revision approval updates the total and preserves the previous amount.
- Allocations may not exceed the budget total and are restricted to draft budgets.
- The executive dashboard and public portal use the same aggregation rules.

See [FINANCIAL_CALCULATIONS.md](docs/FINANCIAL_CALCULATIONS.md) for exact formulas.

## 15. Financial transaction processing

A typical expenditure write:

1. The frontend submits a validated JSON request with a bearer token.
2. Spring Security authenticates the JWT and enforces the controller role.
3. Bean validation rejects missing or invalid fields with `400`.
4. The service resolves departments, fiscal years, allocations, vendors, and projects.
5. The expenditure is persisted in a transaction; money is `BigDecimal`.
6. An audit-log entry records the actor and entity.
7. Analytics and public views reflect the new record on the next read.

Payment writes follow the same pattern and additionally support invoice references used by
duplicate corroboration. Procurement award operations update multiple records and write an
audit entry inside one transaction.

## 16. Revenue and expense management

Expense management is implemented: budgets, allocations, expenditures, payments, and
procurement costs. **Revenue is not part of the current scope.** The schema has no revenue,
tax, grant-inflow, or appropriation-receipt module. Financial dashboards therefore describe
budget execution and spending, not a complete government income statement.

This boundary is intentional and should not be represented as a complete public-finance
accounting suite.

## 17. Audit trail and history

- Every material mutation appends an `audit_log` entry with actor, action, entity type/id,
  details, IP, and timestamp.
- Budget revisions, alert decisions, findings, and procurement awards are preserved as
  history rather than overwritten.
- Alerts carry the model version, explanation, and factor JSON used at generation time.
- Review decisions are append-only and update alert status.
- Audit-log access is limited to `FINANCE_ADMIN` and `AUDITOR`.

## 18. Reporting and analytics

- Executive KPIs: total budget, total expenditure, utilisation, contract value, paid total,
  open/critical alerts, open audit cases, and amount at risk.
- Department, category, and monthly spend series.
- 3D department comparison and trend charts.
- Budget forecast and AI narrative summary.
- Public aggregates and published reports.
- Contract value, paid total, and amount at risk are lifetime figures; the UI labels them.

## 19. Modules

| Module | Backend | Frontend | Data |
| --- | --- | --- | --- |
| Auth | `AuthController`, `AuthService`, `JwtService` | `Login`, auth context | `app_user` |
| Budgets | `BudgetController/Service` | `Budgets` | budget, allocation, revision |
| Departments | `BudgetController` endpoints | `Departments` | department, budget, expenditure |
| Expenditure | `ExpenditureController/Service` | `Expenditures` | expenditure |
| Payments | `PaymentController/Service` | Expenditures | payment |
| Procurement | `ProcurementController/Service` | `Procurement` | procurement, tender, bid, contract |
| Vendors | `VendorController/Service` | Procurement | vendor |
| Projects | `ProjectController/Service` | `Projects` | project, milestone, expenditure |
| Analytics | `AnalyticsController/Service`, `AiClient` | `ExecutiveOverview` | aggregates + AI |
| Anomalies | `AnomalyController/Service` | `Anomalies` | alert, review decision |
| Audit | `AuditController/Service` | `Audit` | audit case, finding, log |
| Public | `PublicController/Service` | `PublicPortal` | published aggregates |
| AI service | FastAPI routes | consumed via backend | in-memory models + `/data` |

## 20. Roles and permissions

| Capability | FINANCE_ADMIN | DEPARTMENT_OFFICER | PROCUREMENT_OFFICER | AUDITOR | PUBLIC |
| --- | --- | --- | --- | --- | --- |
| Public portal | yes | yes | yes | yes | yes |
| View analytics | yes | yes | yes | yes | no |
| Budgets read | yes | yes | yes | yes | no |
| Budget create/submit | yes | yes | no | no | no |
| Budget approve/reject | yes | no | no | no | no |
| Expenditures read | yes | yes | yes | yes | no |
| Expenditures/payments write | yes | yes | no | no | no |
| Procurement/vendors write | yes | no | yes | no | no |
| Project read/write | yes | yes | yes | yes | no |
| Anomaly detection | yes | no | no | yes | no |
| Alert review | yes | no | yes | yes | no |
| Audit cases/findings | yes | no | no | yes | no |
| Audit log | yes | no | no | yes | no |
| User administration | yes | no | no | no | no |

`PUBLIC` accounts receive `403` on internal read endpoints. The actual source of truth is
the controller annotations; this table is a summary.

## 21. Application workflow

![Application workflow](docs/images/system-workflow.png)

```mermaid
sequenceDiagram
    actor User
    participant UI as React SPA
    participant API as Spring Boot
    participant DB as PostgreSQL
    participant AI as FastAPI
    User->>UI: Open route
    UI->>UI: ProtectedRoute checks token
    UI->>API: /api request with Bearer JWT
    API->>API: Authenticate and authorise
    API->>API: Validate request
    API->>DB: Transaction / aggregate query
    alt AI endpoint
        API->>AI: JSON payload
        AI-->>API: model version, signals, disclaimer
        API->>DB: Persist alerts / findings
    end
    API->>DB: Append audit entry for mutations
    API-->>UI: JSON DTO
    UI-->>User: Render result
```

## 22. Data flow

![Data flow](docs/images/data-flow.png)

1. **Capture:** budget, expenditure, payment, procurement, project, and audit forms.
2. **Validate:** bean validation plus service-level business rules.
3. **Authorise:** JWT identity and controller role checks.
4. **Persist:** JPA entities inside transactions; Flyway-owned schema.
5. **Audit:** append actor/action/entity details for material mutations.
6. **Aggregate:** repository queries build department, category, monthly, and KPI series.
7. **Analyse:** the backend sends selected records to the AI service and persists signals.
8. **Publish:** the public service selects only publishable fields and aggregates.
9. **Review:** auditors and procurement users record decisions with comments.

See [DATA_FLOW.md](docs/DATA_FLOW.md) for detailed flows.

## 23. External integrations

- **AI service:** the only external runtime integration. It is an internal Compose service,
  called by the backend over HTTP with short timeouts. Failures return `409`.
- **No government APIs, identity providers, payment rails, banking systems, or cloud
  services are integrated.**
- **No outbound telemetry** is implemented.
- Badge images in README files are static shields.io images; they are not application
  integrations.

## 24. Database design

The 21 tables use surrogate primary keys, explicit foreign keys, uniqueness constraints,
and indexes for aggregation paths. Key design decisions:

- Money: `NUMERIC(19,4)`, mapped to `BigDecimal` with half-up rounding helpers.
- Time: `TIMESTAMPTZ`, mapped to `Instant`.
- Enums: stored as strings for readability and migration stability.
- History: revisions and review decisions are append-only.
- Snapshots: approval and revision records preserve amounts at the time of decision.
- Reporting: aggregate JPQL/native queries in `repo/`; demo lists cap at the latest 300
  expenditures/payments.

See [DATA_MODEL.md](docs/DATA_MODEL.md) for the ER diagram and invariants.

## 25. Installation prerequisites

- Docker Desktop with Compose v2 (Linux containers).
- 4 GB+ RAM available to Docker (more if rebuilding the Maven layer).
- Free host ports or overrides.
- Optional for non-Compose development: Java 21, Maven 3.9, Node 20+, Python 3.12.
- Windows note: use `npm.cmd` if the PowerShell shim for `npm` is unavailable.

## 26. Environment configuration

Copy `.env.example` to `.env` to override development defaults.

| Variable | Default | Purpose |
| --- | --- | --- |
| `POSTGRES_DB` | `civicledger` | Database name |
| `POSTGRES_USER` | `civicledger` | Database user |
| `POSTGRES_PASSWORD` | `civicledger_dev_password` | Development password |
| `JWT_SECRET` | development string | HMAC key; replace before sharing |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24 h) |
| `SEED_DATA` | `true` | Load the deterministic demo dataset |
| `POSTGRES_HOST_PORT` | `5432` | Host port for PostgreSQL |
| `REDIS_HOST_PORT` | `6379` | Host port for Redis |
| `AI_HOST_PORT` | `8000` | Host port for the AI service |
| `BACKEND_HOST_PORT` | `8080` | Host port for the backend |
| `FRONTEND_HOST_PORT` | `3000` | Host port for the frontend |

Container-to-container addresses are fixed (`postgres:5432`, `redis:6379`,
`ai-service:8000`, `backend:8080`).

## 27. Step-by-step installation

```powershell
# 1. Enter the application directory
cd Civic-Ledger-AI

# 2. Optional environment overrides
Copy-Item .env.example .env

# 3. Build and start all services
docker compose up --build -d

# 4. Wait for health
docker compose ps

# 5. Open the UI
Start-Process http://localhost:3000
```

Startup order is enforced: PostgreSQL and Redis → AI service → backend (Flyway + seed) →
frontend. First startup applies `V1__init.sql` and seeds synthetic data when the department
table is empty.

If ports are occupied:

```powershell
$env:POSTGRES_HOST_PORT="55433"
$env:BACKEND_HOST_PORT="18081"
docker compose up -d
```

The frontend still proxies `/api` internally, so the UI remains on port 3000.

## 28. Running the application

### Docker Compose

```powershell
docker compose up -d        # start
docker compose ps           # status
docker compose logs -f backend
docker compose down         # stop, preserve data
docker compose down -v      # stop and delete data volumes
```

### Non-Compose development

```powershell
# AI service
cd ai-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000

# Frontend
cd frontend
npm.cmd install
npm.cmd run dev        # http://localhost:5173, proxies /api to :8080

# Backend: run CivicLedgerApplication with DB_URL/DB_USERNAME/DB_PASSWORD/AI_BASE_URL
```

### Demo accounts

| Username | Role | Password |
| --- | --- | --- |
| `admin` | FINANCE_ADMIN | `Password123!` |
| `dept.officer` | DEPARTMENT_OFFICER | `Password123!` |
| `procurement` | PROCUREMENT_OFFICER | `Password123!` |
| `auditor` | AUDITOR | `Password123!` |
| `public` | PUBLIC | `Password123!` |

Alerts start empty. Open **Anomalies** as an administrator or auditor and run detection.

## 29. API documentation

Base URLs:

- Backend: `http://localhost:8080/api`
- Through nginx: `http://localhost:3000/api`
- AI service: `http://localhost:8000`

All `/api/**` routes require a bearer token except `/api/auth/health`,
`/api/auth/login`, and `/api/public/**`. Internal routes reject the `PUBLIC` role.

Main groups:

| Group | Example routes |
| --- | --- |
| Auth | `POST /auth/login`, `GET /auth/me`, `GET/POST /auth/users` |
| Budgets | `GET/POST /budgets`, `POST /budgets/{id}/submit`, `/approve`, `/reject`, `/allocations`, `/revisions` |
| Expenditure | `GET/POST /expenditures`, `GET/POST /payments`, `GET/POST /vendors` |
| Procurement | `/procurements`, `/tenders`, `/tenders/{id}/bids`, `/award`, `/contracts` |
| Analytics | `/analytics/overview`, `/departments/{id}`, `/forecast`, `/procurement-analysis`, `/project-risk/{id}`, `/summarize` |
| Anomalies | `/anomalies`, `/anomalies/{id}`, `/anomalies/models`, `/detect`, `/{id}/review` |
| Audit | `/audit-cases`, `/audit-cases/{id}/findings`, `/findings/{id}/status`, `/audit-log` |
| Public | `/public/overview`, `/public/projects`, `/public/reports`, `/public/procurement`, `/public/departments` |

Full request/response details and status codes:
[API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md).

## 30. Testing

### Automated tests

```powershell
# Backend (Docker Maven; no local Maven required)
docker run --rm -v "D:/CivicLedger-AI/Civic-Ledger-AI/backend:/workspace" -v civicledger_m2:/root/.m2 `
  -w /workspace maven:3.9-eclipse-temurin-21 mvn -B test

# AI service
cd ai-service
python -m pytest -q

# Frontend typecheck and production build
cd frontend
npm.cmd install
npm.cmd run build
```

Or run the helper:

```powershell
./scripts/run-tests.ps1
```

### API and browser checks

```powershell
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080 -RunDetection
```

The smoke test covers login, auth failures, analytics, model registry, audit access, public
access, and `PUBLIC` denial across internal routes. A headless-browser check verifies that
all frontend routes render without console or page errors.

Executed results and caveats: [VERIFICATION.md](docs/VERIFICATION.md).

## 31. Deployment

The Compose stack is suitable for local evaluation and demonstrations. It is **not
production-hardened**. Deployment guidance covers configuration, health checks, logs,
backups, schema changes, troubleshooting, and a hardening checklist.

See [DEPLOYMENT.md](docs/DEPLOYMENT.md) and
[deployment architecture](docs/images/deployment-architecture.png).

## 32. Security considerations

- JWT is HMAC-SHA-256 signed; tokens expire after 24 hours by default.
- Stateless authentication; no server-side session store.
- Role checks are enforced on controllers, including explicit internal-role lists.
- The `PUBLIC` role cannot access internal read or write routes.
- Passwords are stored using BCrypt.
- Validation errors, authentication failures, authorisation failures, missing resources,
  state conflicts, and unexpected errors have distinct status codes.
- CORS is restricted to local development origins by default.
- Public report signing is disabled in configuration.
- No secrets are committed; `.env` is ignored. The example JWT secret and demo passwords
  are development-only and must be replaced.

Production responsibilities not included: TLS, secret manager, rate limiting, account
lockout, token revocation, WAF, backups, monitoring, and a hardened database configuration.

## 33. Data validation and error handling

- Bean validation enforces required fields, amounts, and formats.
- Service rules enforce state transitions, allocation limits, duplicate decisions, and
  ownership relationships.
- `404` covers unknown resources and unknown routes.
- `409` covers invalid state transitions and AI unavailability.
- `403` is returned for authenticated users lacking a role.
- `401` is returned for bad credentials or invalid/expired tokens.
- `500` responses do not expose internal exception details.
- AI responses are validated before persistence; a failed AI call does not create alerts.

## 34. Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| Port already allocated | Another service uses 5432/8080/3000 | Set `*_HOST_PORT` overrides |
| Backend unhealthy | Database not ready, migration mismatch, bad credentials | `docker compose logs backend`, check `DB_*` |
| `409 AI service is currently unavailable` | AI container down or slow | Check AI `/health` and Compose status |
| Frontend API 502 | Backend unhealthy or nginx proxy issue | Check backend health and `frontend/nginx.conf` |
| `npm` not recognised | Windows PowerShell shim | Use `npm.cmd` |
| No local Maven | Expected | Use the Docker Maven command |
| Seeded data missing | Volume contains existing data | `docker compose down -v` for a clean demo |
| Alerts empty | Detection has not run | Open Anomalies and run detection |

## 35. Future enhancements

- Pagination and retention policies for expenditures, payments, and audit logs.
- Production identity integration (OIDC/SAML) and token revocation.
- Async AI processing with a job queue, retries, and circuit breaking.
- Additional anomaly features (vendor history, seasonality, text references).
- Model monitoring, drift detection, and reviewer feedback loops.
- Revenue/appropriation modules if the scope expands.
- Report export (PDF/CSV) with signing and publication workflow.
- Redis-backed caching and distributed session/rate-limit support.
- Frontend bundle splitting and route-level lazy loading.
- Expanded integration and contract tests against PostgreSQL.

These are proposals, not implemented features.

## 36. Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and
[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md). Report vulnerabilities privately as described in
[SECURITY.md](SECURITY.md). Never include real public-finance, personal, or confidential data
in issues, tests, or fixtures.

## 37. Author

**N J Bala Manikantan**

- GitHub: [@Njbalamani](https://github.com/Njbalamani)
- Repository: [Njbalamani/CIVIC-LEDGER-AI](https://github.com/Njbalamani/CIVIC-LEDGER-AI)

## 38. License

Released under the [MIT License](LICENSE).

Copyright (c) 2026 N J Bala Manikantan.
