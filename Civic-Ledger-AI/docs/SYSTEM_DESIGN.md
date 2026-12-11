# System design

This document describes how CIVIC-LEDGER-AI is decomposed into modules, where transactions
and authorisation boundaries sit, and why the system uses a modular monolith with an isolated
analytics service.

![Component interaction](images/module-interaction.png)

## Design goals

1. One transactional system of record for financial state.
2. Explicit lifecycle states instead of free-form status edits.
3. Authorisation enforced at the API boundary.
4. Audit evidence produced as part of the same request.
5. AI isolated so it can fail, change, or be replaced without risking financial writes.
6. A public contract that is read-only and deliberately narrower than internal views.
7. Reproducible environments and deterministic demo data.

## Service decomposition

| Service | Bounded responsibility | Write access |
| --- | --- | --- |
| frontend | Presentation, routing, client validation, session display | No direct database access |
| backend | Auth, domain rules, transactions, audit, AI orchestration | Only writer to PostgreSQL |
| ai-service | Stateless analysis and model registry | Writes only its own `/data` metadata |
| postgres | Durable system of record | N/A |
| redis | Extension point for cache/session | Not used by business logic today |

The backend never exposes a generic query endpoint. Every read and write is a domain route
with DTOs and role checks. This keeps the public contract and internal contract separate.

## Backend module map

```mermaid
flowchart LR
    subgraph Web
        AC[AuthController]
        BC[BudgetController]
        EC[ExpenditureController]
        PC[PaymentController]
        PR[ProcurementController]
        VC[VendorController]
        PJC[ProjectController]
        ANC[AnalyticsController]
        ALC[AnomalyController]
        AUC[AuditController]
        PUBC[PublicController]
    end
    subgraph Services
        AS[AuthService]
        BS[BudgetService]
        ES[ExpenditureService]
        PS[PaymentService]
        PRS[ProcurementService]
        VS[VendorService]
        PJS[ProjectService]
        ANS[AnalyticsService]
        ANOS[AnomalyService]
        AUS[AuditService]
        PUBS[PublicService]
        AIC[AiClient]
        ATS[AuditTrailService]
    end
    subgraph Persistence
        REPOS[Spring Data repositories]
        DB[(PostgreSQL)]
    end
    Web --> Services
    Services --> REPOS --> DB
    ANS --> AIC
    ANOS --> AIC
    Services --> ATS --> REPOS
```

## Module responsibilities

### Authentication and users

- Login verifies BCrypt credentials and issues a signed JWT with subject and role claims.
- `JwtAuthenticationFilter` validates the token and populates the security context.
- `AppUserDetailsService` resolves the user; `CurrentUser` exposes the authenticated actor.
- User administration is restricted to `FINANCE_ADMIN`.

### Budgets and departments

- Budget creation validates the fiscal year and department combination.
- Status transitions are service-enforced; invalid transitions return `409`.
- Allocations are summed before insert to prevent exceeding the budget total.
- Revision requests preserve previous/new amount and require a decision by finance.
- Department aggregates combine approved budget totals with recorded expenditure.

### Expenditure and payments

- Expenditure validates linked entities and amount bounds.
- Payments support contract/procurement references and invoice numbers.
- Duplicate-invoice corroboration is a backend query over recorded payments; it does not
  depend on the AI service.
- Money helpers apply scale and rounding consistently.

### Procurement

- Procurement status changes are restricted transitions.
- Tender bids carry vendor, amount, submission time, and evaluation status.
- Awarding a bid updates bid, tender, and procurement state and writes an audit entry in one
  transaction.
- Contracts and vendor qualification are managed through dedicated services.

### Projects

- Project spend is aggregated from linked expenditures rather than stored twice.
- Milestones track planned and completed dates; progress updates validate the 0–100 range.
- Risk scoring is requested explicitly from the AI service; it is not persisted as project
  state.

### Analytics and AI orchestration

- `AnalyticsService` assembles payloads from repository aggregates.
- `AiClient` sends snake_case JSON to FastAPI with short timeouts.
- AI failures produce a `409` with a clear message; no synthetic result is fabricated.
- Returned model versions and disclaimers are passed through to the UI.

### Anomalies and review

- Detection gathers expenditures, payments, vendor context, and budget context.
- The AI service returns candidate signals; the backend persists eligible alerts.
- De-duplication uses `(alert_type, expenditure_id)` or `(alert_type, vendor_id)` for
  vendor-level alerts, so re-runs are idempotent.
- Review decisions are append-only and update alert status.

### Audit

- Audit cases group findings; findings have independent status and amount at risk.
- `AuditTrailService` appends actor/action/entity/details/IP/time for material mutations.
- Audit-log reads are restricted to finance administrators and auditors.

### Public reporting

- `PublicService` selects only published aggregates and documents.
- Internal identifiers, audit notes, and unreviewed AI alerts are excluded.
- Public routes are unauthenticated, but no internal route accepts the `PUBLIC` role.

## Transaction boundaries

| Operation | Atomic unit |
| --- | --- |
| Budget create/submit/approve/reject | Budget row plus audit entry |
| Allocation create | Sum check plus allocation insert |
| Revision decision | Revision status plus budget total plus audit entry |
| Expenditure/payment create | Record insert plus audit entry |
| Bid award | Bid, tender, procurement, contract state plus audit entry |
| Alert detection | Alerts inserted in one request; existing alerts skipped |
| Alert review | Review decision insert plus alert status update |
| Audit finding status | Finding update plus audit entry |

## State machines

### Budget

```text
DRAFT ──submit──> PENDING_APPROVAL ──approve──> APPROVED ──revise──> REVISED ──close──> CLOSED
                            │
                            └──reject──> REJECTED
```

### Alert review

```text
OPEN ──review──> UNDER_REVIEW ──> CONFIRMED
                              ├──> DISMISSED
                              └──> RESOLVED
```

### Procurement

```text
PLANNED ──> TENDERING ──> EVALUATION ──> AWARDED ──> CONTRACTED ──> IN_PROGRESS ──> COMPLETED
    └──────────────────────────── cancelled ────────────────────────────────────────> CANCELLED
```

The exact enum values and allowed transitions are defined in the backend services and
`DomainEnums`.

## Security boundaries

1. **Edge:** nginx serves static files and proxies `/api`; it does not authorise requests.
2. **API:** Spring Security validates JWTs and controllers enforce roles.
3. **Domain:** services validate ownership and state relationships.
4. **Database:** constraints and foreign keys protect referential integrity.
5. **Public contract:** separate controller/service path with a deliberately limited DTO.

UI route protection is a usability feature, not a security control. Every protected action is
also enforced by the API.

## Error handling strategy

- Validation failures: `400` with field-level detail.
- Authentication failures: `401`.
- Role failures: `403`.
- Unknown resources/routes: `404`.
- State conflicts and AI unavailability: `409`.
- Unexpected failures: `500` with no internal stack trace in the response.

## Design trade-offs

| Decision | Benefit | Cost |
| --- | --- | --- |
| Modular monolith | Simple transactions and audit consistency | Single deployable backend |
| Sync AI calls | Straightforward request/response UX | AI latency affects request time |
| Deterministic seed | Reproducible demos and tests | Not representative of real agencies |
| No blockchain | No unsupported trust claims | Central operator is trusted |
| Redis provisioned but unused | Clear extension point | Extra container to operate |
| Public/internal DTO split | Clear disclosure boundary | Some mapping duplication |

## Related documents

- [Architecture](ARCHITECTURE.md)
- [Data flow](DATA_FLOW.md)
- [Data model](DATA_MODEL.md)
- [API documentation](API_DOCUMENTATION.md)
- [AI evaluation](AI_EVALUATION.md)
