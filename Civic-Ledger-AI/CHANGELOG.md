# Changelog

All notable changes to CIVIC-LEDGER-AI are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project
uses semantic versioning.

## [1.0.0] - 2026-12-11

### Added

- Spring Boot backend for authentication, budgets, expenditures, payments, procurement,
  projects, vendors, analytics, anomalies, audit, and public reporting.
- Flyway-managed PostgreSQL schema with 21 tables and a deterministic synthetic seed.
- FastAPI analytics service with anomaly, duplicate, forecast, procurement, project-risk,
  and narrative-summary endpoints.
- React dashboard and unauthenticated public portal with role-aware routing.
- JWT authentication, BCrypt passwords, and explicit controller-level role checks.
- Append-style audit log and review-decision history.
- Docker Compose stack with health checks, startup ordering, and configurable host ports.
- JUnit and pytest suites, an API smoke test, a test runner, and a headless-browser route
  check.
- Architecture, data model, API, financial-calculation, AI-evaluation, deployment, and
  verification documentation.
- MIT License.

### Changed

- Internal controllers now require an explicit internal role; the `PUBLIC` role is denied
  on all internal read endpoints.
- Unknown API routes return `404` instead of `500`.
- Anomaly detection de-duplicates vendor-level alerts by alert type and vendor, making
  re-runs idempotent.

### Known limitations

- Data and AI metrics are synthetic; no production or government data is included.
- Revenue/appropriation inflows are out of scope; the system covers budget execution and
  expenditure.
- Redis is provisioned but not on the current business critical path.
- The Compose deployment is a demonstration configuration and is not production-hardened.
