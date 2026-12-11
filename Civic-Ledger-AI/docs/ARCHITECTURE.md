# Architecture

![System architecture](images/architecture.png)

Related: [system design](SYSTEM_DESIGN.md), [data flow](DATA_FLOW.md),
[deployment](DEPLOYMENT.md), [API documentation](API_DOCUMENTATION.md).

## Components

| Component  | Technology | Responsibility |
| ---------- | ---------- | -------------- |
| `frontend` | React 18, Vite, TypeScript, nginx | Dashboard, public portal, `/api` reverse proxy |
| `backend`  | Spring Boot 3.3.5, Spring Security, JPA, Flyway | Auth, domain rules, persistence, AI orchestration |
| `ai-service` | FastAPI, scikit-learn, NumPy | Anomaly scoring, forecasting, risk and screening models |
| `postgres` | PostgreSQL 16 | System of record; schema owned by Flyway |
| `redis`    | Redis 7 | Provisioned cache/session extension point; not on the critical path |

## Request flow

```mermaid
sequenceDiagram
    participant U as Browser
    participant N as nginx (frontend)
    participant B as Spring Boot
    participant P as PostgreSQL
    participant A as FastAPI

    U->>N: GET / and static assets
    U->>N: /api/* (Bearer JWT)
    N->>B: proxy /api/*
    B->>B: JWT filter + @PreAuthorize
    B->>P: JPA queries / transaction
    alt AI endpoint requested
        B->>A: REST JSON payload
        A-->>B: model version, findings, disclaimer
        B->>P: persist alerts/findings/decisions
    end
    B-->>N: JSON DTOs
    N-->>U: JSON
```

## Backend layering

```text
web/          REST controllers, role annotations, HTTP status mapping
service/      business rules, Money helpers, AI orchestration, audit trail
repo/         Spring Data interfaces, JPQL/native aggregate queries
domain/       JPA entities and enums
dto/          immutable request/response records
security/     JWT service, filter, principal resolution
exception/    NotFound / validation / access-denied / generic handlers
config/       security, CORS, seeder, Jackson, AI client settings
```

Key rules:

- `spring.jpa.hibernate.ddl-auto=validate` — the database schema is migration-owned.
- Financial values are `BigDecimal` stored as `NUMERIC(19,4)`; time is `Instant`/`TIMESTAMPTZ`.
- Denormalised snapshot fields (e.g. `approvedAmount` on revisions) preserve history.
- Controllers return DTOs, never entities.
- Mutating operations write an audit-log entry (actor, action, entity, details).

## Security model

- Login: `POST /api/auth/login` → signed JWT (HMAC-SHA-256) with `sub` and `role` claims.
- Stateless bearer authentication; no server-side sessions.
- Role hierarchy is explicit per endpoint via `@PreAuthorize`.
- Internal read endpoints require one of `FINANCE_ADMIN`, `DEPARTMENT_OFFICER`,
  `PROCUREMENT_OFFICER`, `AUDITOR`; `PUBLIC` is denied.
- `/api/public/**` and `/api/auth/health` are unauthenticated; `/api/auth/me` is available
  to any authenticated account.
- 401 is returned for bad credentials/invalid tokens, 403 for missing role, 404 for
  unknown resources, 409 for state conflicts and unavailable AI dependency.

Roles:

| Role | Capabilities |
| ---- | ------------ |
| FINANCE_ADMIN | Full read; budgets, approvals, revisions, users |
| DEPARTMENT_OFFICER | Department budgets, expenditures, payments, projects |
| PROCUREMENT_OFFICER | Procurement lifecycle, vendors, AI screening, alert review |
| AUDITOR | Audit workspace, detection, alert review, read analytics |
| PUBLIC | Public portal only |

## Startup and health

1. PostgreSQL and Redis become healthy.
2. AI service loads/trains models into `/data` and answers `/health`.
3. Backend waits for all three, applies Flyway, seeds demo data if the department table
   is empty, then serves traffic.
4. Frontend starts after the backend is healthy.

Compose health checks: `pg_isready`, `redis-cli ping`, AI `/health`, backend
`/actuator/health`, and nginx serving the SPA.

## AI integration contract

The backend sends snake_case JSON and reads the AI service's raw JSON:

- anomaly payload: `fiscal_year`, `records[]`, `budget_context[]`
- responses include `model_version`, `alerts[]`/`findings[]`, `summary`, `disclaimer`
- UI surfaces model versions and disclaimers; AI failures return `409` with a clear
  "AI service is currently unavailable" message rather than fabricated results.

Persistence and idempotency:

- Alert dedupe key is `(alert_type, expenditure_id)` or, for vendor-level alerts,
  `(alert_type, vendor_id)`.
- Duplicate-invoice corroboration runs in the backend from recorded payments.
- Re-running detection does not duplicate existing alerts.
- Review decisions update alert status and append decision history.

## Design trade-offs

- **Modular monolith** backend: simpler transactions and auditing than microservices,
  while the AI layer is isolated for independent iteration.
- **Synchronous AI calls** with short timeouts keep the demo simple; production should
  add retries, circuit breaking and a job queue for long runs.
- **Synthetic deterministic seed** (seed 42) makes demos reproducible; it is explicitly
  not real government data.
- Redis is included for parity with the intended architecture but business data and
  inference state currently live in PostgreSQL and the AI `/data` volume.
