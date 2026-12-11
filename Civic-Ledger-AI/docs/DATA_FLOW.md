# Data flow

This document follows data from capture to publication, including validation, transaction
boundaries, audit propagation, analytics, and public filtering.

![Data flow](images/data-flow.png)

## High-level flow

```mermaid
flowchart LR
    subgraph Sources
        F[Finance forms]
        D[Department forms]
        P[Procurement forms]
        PR[Project forms]
        A[Audit forms]
    end
    F --> V[Validation and authorisation]
    D --> V
    P --> V
    PR --> V
    A --> V
    V --> S[Domain services]
    S --> T{Transaction}
    T --> DB[(PostgreSQL)]
    T --> L[Audit log]
    DB --> AG[Aggregate queries]
    AG --> R[Reports and dashboards]
    AG --> AI[AI payloads]
    AI --> SIG[Review signals]
    SIG --> DB
    DB --> PUB[Public filtering]
    PUB --> PORTAL[Public portal]
```

## 1. Data capture

| Source | Data | Entry point |
| --- | --- | --- |
| Finance | Budgets, allocations, revisions, approvals | `/budgets` |
| Departments | Expenditures, payments | `/expenditures` |
| Procurement | Procurements, tenders, bids, awards, contracts, vendors | `/procurement` |
| Projects | Projects, milestones, progress | `/projects` |
| Audit | Cases, findings, status changes, review decisions | `/audit` |
| Public | Read-only published aggregates and documents | `/portal` |

## 2. Validation and authorisation

```mermaid
sequenceDiagram
    participant U as User
    participant UI as Frontend
    participant JWT as JWT filter
    participant C as Controller
    participant V as Validation
    participant S as Service
    U->>UI: Submit form
    UI->>UI: Client-side required/format checks
    UI->>JWT: Request + Bearer token
    JWT->>JWT: Verify signature and expiry
    JWT->>C: Authenticated principal + role
    C->>C: @PreAuthorize role check
    C->>V: DTO bean validation
    V->>S: Valid command
    S->>S: Business rules and relationships
    S-->>C: Result or domain exception
    C-->>UI: DTO or mapped error status
```

Two independent layers protect writes:

1. **HTTP boundary:** authentication and controller role checks.
2. **Domain boundary:** entity existence, ownership, state transitions, and amount limits.

Client-side checks improve usability but are never treated as security controls.

## 3. Persistence and audit

For a material mutation, the service writes the domain change and the audit entry inside the
same transaction. If either fails, both roll back.

```mermaid
sequenceDiagram
    participant S as Service
    participant R as Repository
    participant DB as PostgreSQL
    participant AT as Audit trail
    S->>R: Save domain entity
    R->>DB: INSERT/UPDATE
    S->>AT: record(actor, action, entity, details)
    AT->>DB: INSERT audit_log
    DB-->>S: Commit
```

Audit records contain actor, action, entity type/id, details, IP address, and timestamp.
Review decisions are append-only; budget revisions preserve previous amounts.

## 4. Aggregation

Repository queries build the read models used by dashboards:

- approved budget totals by fiscal year
- expenditure by department, category, and month
- paid payment totals
- active contract value
- duplicate invoice groups
- alert counts by status and severity
- unresolved audit amount at risk

The demo caps expenditure and payment list views at the latest 300 rows; aggregates cover the
selected set in the database. No separate reporting store is used.

## 5. AI data flow

```mermaid
sequenceDiagram
    participant B as Backend
    participant AI as FastAPI
    participant DB as PostgreSQL
    B->>DB: Read expenditures, payments, budgets, vendors
    B->>AI: POST JSON (snake_case)
    AI->>AI: Prepare features and score
    AI-->>B: model_version, alerts/findings, factors, disclaimer
    B->>B: Validate response and de-duplicate
    B->>DB: Persist alerts (and review history later)
    B-->>B: Return signals to UI
```

- The backend is the only client of the AI service.
- AI calls are synchronous with short timeouts; failure returns `409`.
- AI outputs never modify budget, expenditure, payment, or contract values.
- Detection de-duplicates by `(alert_type, expenditure_id)` or, for vendor-level signals,
  `(alert_type, vendor_id)`.
- Every alert stores the model version and factor JSON used at generation time.

## 6. Review flow

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> UNDER_REVIEW: INVESTIGATE / REQUEST_INFORMATION
    OPEN --> DISMISSED: DISMISS_FALSE_POSITIVE
    OPEN --> CONFIRMED: CONFIRM_CONCERN
    OPEN --> RESOLVED: RESOLVE
    UNDER_REVIEW --> CONFIRMED
    UNDER_REVIEW --> DISMISSED
    UNDER_REVIEW --> RESOLVED
    CONFIRMED --> RESOLVED
    DISMISSED --> [*]
    RESOLVED --> [*]
```

Each review appends a `review_decision` row with reviewer, decision, comments, and creation
time. The alert status is updated in the same request.

## 7. Public filtering

The public contract is built from a separate service and DTO set. It includes:

- approved/revised/closed budget totals and recorded expenditure,
- utilisation, department count, project count, and active tender count,
- department/category/monthly aggregates,
- published projects, tenders, and reports,
- a data note stating that records are synthetic.

It excludes:

- internal identifiers and user data,
- audit cases, findings, notes, and the audit log,
- anomaly alerts, model outputs, and review decisions,
- unreviewed or unpublished project and report records.

## 8. Data retention and lifecycle

- Financial and audit records are retained indefinitely in the demo.
- No soft-delete or archival workflow is implemented.
- Resetting the demo deletes all Docker volumes and reseeds deterministic data.
- Production retention, archiving, and legal-hold policies are out of scope.

## Related documents

- [Architecture](ARCHITECTURE.md)
- [System design](SYSTEM_DESIGN.md)
- [Data model](DATA_MODEL.md)
- [AI evaluation](AI_EVALUATION.md)
- [Financial calculations](FINANCIAL_CALCULATIONS.md)
