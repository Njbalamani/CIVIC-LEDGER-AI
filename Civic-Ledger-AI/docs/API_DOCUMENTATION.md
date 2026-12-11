# API reference

Base URLs:

- Direct backend: `http://localhost:8080/api`
- Through the frontend proxy: `http://localhost:3000/api`
- Host-port overrides apply only to the host side (containers always use 8080/8000).

All `/api/**` routes require `Authorization: Bearer <jwt>` except `/api/auth/health`,
`/api/auth/login` and `/api/public/**`. JSON is UTF-8. Requests with unknown bodies or
invalid enum/date values return `400`.

## Authentication

| Method | Path | Access | Purpose |
| ------ | ---- | ------ | ------- |
| GET | `/api/auth/health` | public | Liveness string |
| POST | `/api/auth/login` | public | Exchange credentials for JWT |
| GET | `/api/auth/me` | any authenticated | Current profile |
| GET | `/api/auth/users` | FINANCE_ADMIN | List users |
| POST | `/api/auth/users` | FINANCE_ADMIN | Create a user |

```http
POST /api/auth/login
Content-Type: application/json

{ "username": "auditor", "password": "Password123!" }
```

Response: `token`, `tokenType` (`Bearer`), `expiresInMs`, `user` (`id`, `username`,
`fullName`, `email`, `role`, `departmentId`, `active`).

## Budgets and departments

Access: internal roles (FINANCE_ADMIN, DEPARTMENT_OFFICER, PROCUREMENT_OFFICER, AUDITOR)
unless narrowed below.

| Method | Path | Notes |
| ------ | ---- | ----- |
| GET | `/api/departments` | List departments |
| POST | `/api/departments` | FINANCE_ADMIN |
| GET | `/api/fiscal-years` | List fiscal years |
| POST | `/api/fiscal-years` | FINANCE_ADMIN |
| GET | `/api/budgets?fiscalYearId=` | Filter by year |
| GET | `/api/budgets/{id}` | Budget detail |
| POST | `/api/budgets` | FINANCE_ADMIN / DEPARTMENT_OFFICER |
| POST | `/api/budgets/{id}/submit` | FINANCE_ADMIN / DEPARTMENT_OFFICER |
| POST | `/api/budgets/{id}/approve` | FINANCE_ADMIN |
| POST | `/api/budgets/{id}/reject` | FINANCE_ADMIN |
| POST | `/api/budgets/{id}/allocations` | FINANCE_ADMIN / DEPARTMENT_OFFICER |
| GET | `/api/budgets/{id}/revisions` | List revisions |
| POST | `/api/budgets/{id}/revisions` | FINANCE_ADMIN / DEPARTMENT_OFFICER |
| POST | `/api/budgets/{id}/revisions/{revisionId}/decision` | FINANCE_ADMIN |

Create budget body: `fiscalYearId`, `departmentId`, `title`, `totalAmount`, `notes`.

## Expenditure, payments, vendors

| Method | Path | Notes |
| ------ | ---- | ----- |
| GET | `/api/expenditures?fiscalYearId=&departmentId=` | Latest 300 |
| POST | `/api/expenditures` | FINANCE_ADMIN / DEPARTMENT_OFFICER |
| GET | `/api/payments` | Latest 300 |
| POST | `/api/payments` | FINANCE_ADMIN / DEPARTMENT_OFFICER |
| GET | `/api/vendors?q=` | Search by name/registration |
| POST | `/api/vendors` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| PUT | `/api/vendors/{id}/qualification` | FINANCE_ADMIN / PROCUREMENT_OFFICER |

Expenditure body: `departmentId`, `fiscalYearId`, optional `budgetAllocationId`,
`vendorId`, `projectId`; required `category`, `amount` (≥ 0.01), `expenditureDate`;
optional `description`, `invoiceReference`, `paymentReference`.

Payment body: `vendorId`, optional `contractId`, `procurementId`, `invoiceNumber`;
required `amount` (≥ 0.01), `currency`, `paymentDate`; optional `reference`, `description`.

## Procurement

| Method | Path | Notes |
| ------ | ---- | ----- |
| GET | `/api/procurements?status=` | List |
| POST | `/api/procurements` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| PATCH | `/api/procurements/{id}/status` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| GET | `/api/tenders` | List |
| GET | `/api/tenders/{id}` | Tender with bids |
| POST | `/api/tenders` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| POST | `/api/tenders/{id}/bids` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| POST | `/api/tenders/{id}/bids/{bidId}/evaluate?status=` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| POST | `/api/tenders/{id}/award` | Body `{ "bidId": 1 }` |
| GET | `/api/contracts` | List |
| POST | `/api/contracts` | FINANCE_ADMIN / PROCUREMENT_OFFICER |
| PATCH | `/api/contracts/{id}/status` | FINANCE_ADMIN / PROCUREMENT_OFFICER |

## Analytics

| Method | Path | Access |
| ------ | ---- | ------ |
| GET | `/api/analytics/overview?year=` | internal roles |
| GET | `/api/analytics/departments/{id}?year=` | internal roles |
| POST | `/api/analytics/forecast?year=` | internal roles |
| POST | `/api/analytics/procurement-analysis` | FINANCE_ADMIN, PROCUREMENT_OFFICER, AUDITOR |
| POST | `/api/analytics/project-risk/{id}` | FINANCE_ADMIN, AUDITOR, DEPARTMENT_OFFICER |
| POST | `/api/analytics/summarize?year=` | internal roles |

AI-backed responses include `model_version`; summarise and screening endpoints also
return `disclaimer`. If the AI service is unavailable the backend returns `409`.

## Anomalies

| Method | Path | Access |
| ------ | ---- | ------ |
| GET | `/api/anomalies?status=` | internal roles |
| GET | `/api/anomalies/{id}` | internal roles |
| GET | `/api/anomalies/models` | internal roles |
| POST | `/api/anomalies/detect?year=` | FINANCE_ADMIN, AUDITOR |
| POST | `/api/anomalies/{id}/review` | FINANCE_ADMIN, AUDITOR, PROCUREMENT_OFFICER |

Review body: `{ "decision": "INVESTIGATE", "comments": "..." }` where decision is one of
`INVESTIGATE`, `CONFIRM_CONCERN`, `DISMISS_FALSE_POSITIVE`, `REQUEST_INFORMATION`,
`RESOLVE`.

Detection returns `created`, `skipped`, `modelVersion`, current open `alerts` and a
`note` reminding reviewers that outputs are signals, not proof. It is idempotent by
alert type + expenditure/vendor.

## Audit

| Method | Path | Access |
| ------ | ---- | ------ |
| GET | `/api/audit-cases` | internal roles |
| GET | `/api/audit-cases/{id}` | internal roles |
| POST | `/api/audit-cases` | FINANCE_ADMIN, AUDITOR |
| POST | `/api/audit-cases/{id}/findings` | FINANCE_ADMIN, AUDITOR |
| PATCH | `/api/findings/{id}/status` | FINANCE_ADMIN, AUDITOR |
| POST | `/api/audit-cases/{id}/close` | FINANCE_ADMIN, AUDITOR |
| GET | `/api/audit-log` | FINANCE_ADMIN, AUDITOR |

Note the hyphenated path (`audit-cases`), not `/audit/cases`.

## Public portal (no auth)

| Method | Path | Returns |
| ------ | ---- | ------- |
| GET | `/api/public/overview?year=` | Published budget/spend, department and category spend, trends, projects, reports, `dataNote` |
| GET | `/api/public/projects` | Published projects |
| GET | `/api/public/projects/{id}` | Project detail |
| GET | `/api/public/reports` | Published reports |
| GET | `/api/public/procurement?q=` | Open tenders |
| GET | `/api/public/departments?year=` | Department spend rows |

## Errors

```json
{
  "timestamp": "2026-12-11T17:05:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have permission to perform this action"
}
```

| Status | Cause |
| ------ | ----- |
| 400 | Validation failure or invalid argument |
| 401 | Bad credentials, missing/invalid/expired token |
| 403 | Authenticated but role not permitted |
| 404 | Unknown id, fiscal year or route |
| 409 | Invalid state transition or AI service unavailable |
| 500 | Unexpected server error (no internal details leaked) |
