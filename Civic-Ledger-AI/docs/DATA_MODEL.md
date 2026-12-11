# Data model

![Entity relationship diagram](images/entity-relationship.png)

The schema is owned by Flyway (`backend/src/main/resources/db/migration/V1__init.sql`) and
validated by Hibernate (`ddl-auto=validate`). There are 21 tables. Money is
`NUMERIC(19,4)`; timestamps are `TIMESTAMPTZ`; enums are stored as strings.

## Table groups

| Group | Tables |
| ----- | ------ |
| Organisation | `government_department`, `fiscal_year`, `app_user` |
| Budgeting | `budget`, `budget_allocation`, `budget_revision` |
| Finance | `expenditure`, `payment`, `vendor` |
| Procurement | `procurement`, `tender`, `bid`, `contract` |
| Delivery | `public_project`, `project_milestone` |
| Assurance | `audit_case`, `audit_finding`, `anomaly_alert`, `review_decision` |
| Transparency | `public_report`, `audit_log` |

## Core relationships

```mermaid
erDiagram
    government_department ||--o{ budget : owns
    government_department ||--o{ expenditure : incurs
    government_department ||--o{ procurement : runs
    government_department ||--o{ public_project : delivers
    fiscal_year ||--o{ budget : covers
    fiscal_year ||--o{ expenditure : covers
    budget ||--o{ budget_allocation : contains
    budget ||--o{ budget_revision : revised_by
    budget_allocation ||--o{ expenditure : funds
    vendor ||--o{ expenditure : supplied
    vendor ||--o{ payment : receives
    vendor ||--o{ bid : submits
    vendor ||--o{ contract : holds
    public_project ||--o{ expenditure : consumes
    public_project ||--o{ project_milestone : tracks
    procurement ||--o{ tender : issued_via
    procurement ||--o{ contract : results_in
    procurement ||--o{ payment : paid_by
    tender ||--o{ bid : receives
    contract ||--o{ payment : settled_by
    expenditure ||--o{ anomaly_alert : flagged_in
    vendor ||--o{ anomaly_alert : flagged_in
    anomaly_alert ||--o{ review_decision : reviewed_by
    audit_case ||--o{ audit_finding : contains
    app_user }o--|| government_department : belongs_to
```

## Key invariants

### Budgets

- A budget is unique per `(fiscal_year, department)`.
- `total_amount` must be ≥ 0; allocations are program-level breakdowns.
- Status flow: `DRAFT → PENDING_APPROVAL → APPROVED/REJECTED`, then `REVISED` or `CLOSED`.
- Revisions store the requested amount and reason; approval updates the budget total.
- Allocation totals may not exceed the parent budget total.
- `created_by` / `approved_by` preserve actors; timestamps are immutable history.

### Expenditure and payments

- An expenditure links department + fiscal year, optionally allocation, vendor and project.
- `amount ≥ 0.01`; invoice and payment references are optional but used for duplicate checks.
- Payments may reference a vendor, contract and procurement; only `PAID` payments count
  toward paid totals.
- Duplicate detection groups payments by `(vendor_id, invoice_number)` with count > 1.

### Procurement

- Procurement lifecycle: `PLANNED → TENDERING → EVALUATION → AWARDED → CONTRACTED →
  IN_PROGRESS → COMPLETED`, with `CANCELLED` as an exit state.
- Tenders belong to a procurement; bids belong to a tender and a vendor.
- Bids carry amount, submission time and evaluation status (`SUBMITTED`,
  `UNDER_EVALUATION`, `TECHNICALLY_QUALIFIED`, `DISQUALIFIED`, `AWARDED`, `REJECTED`).
- Awarding selects one bid, updates tender/procurement state and writes an audit entry.
- Contracts reference procurement/vendor and carry value, dates and status.

### Projects

- Projects expose approved budget, current expenditure, progress percent, location and
  status.
- Current expenditure is aggregated from linked expenditures; utilisation is derived.
- Milestones have planned dates and completion status; completing milestones can move
  project progress to 100 %.

### Assurance and transparency

- Anomaly alerts reference expenditure/vendor/project, severity, score, model version,
  explanation and `factors_json`.
- Alert status: `OPEN`, `UNDER_REVIEW`, `CONFIRMED`, `DISMISSED`, `RESOLVED`.
- Review decisions are append-only and drive the alert status.
- Audit cases group findings; findings carry severity, status and optional amount at risk.
- Public reports are published snapshots; public endpoints never expose internal notes.
- `audit_log` records actor, action, entity type/id, details, IP and timestamp.

## Indexing and reporting

Aggregate queries are implemented as JPQL/native queries in `repo/`:

- budget totals for a year (approved/revised/closed budgets)
- budget and expenditure totals by department
- expenditure totals by category and by month
- active contract value (excluding terminated contracts)
- paid payment totals
- duplicate invoice groups
- open amount at risk (unresolved audit findings)
- alert counts by status and severity

Lists are intentionally small for the demo: expenditure and payment views cap at the
latest 300 records; other lists return the full seeded set. Production should add
pagination, archiving and reporting replicas.
