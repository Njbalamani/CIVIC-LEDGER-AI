<div align="center">

# CIVIC-LEDGER-AI

### Public-finance transparency and budget intelligence, built as a verifiable full-stack system

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6.svg)](https://www.typescriptlang.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.115-009688.svg)](https://fastapi.tiangolo.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1.svg)](https://www.postgresql.org/)
[![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED.svg)](https://docs.docker.com/compose/)

[Application](#application) · [Architecture](#system-architecture) · [Features](#core-features) · [Quick start](#quick-start) · [Documentation](#documentation) · [Author](#author)

</div>

> **Demonstration system, not an official financial record.**
> All seeded data is synthetic. AI outputs are **review signals, not proof of fraud or
> wrongdoing**, and every AI-generated finding requires human review. This project has no
> government integration, certification, or production financial data.

---

## Application

CIVIC-LEDGER-AI is a containerised platform for public budget execution, expenditure
tracking, procurement oversight, audit assurance, and public transparency. It combines a
Spring Boot system of record, a FastAPI analytics service, and a React dashboard behind a
single Docker Compose stack.

| System architecture | Application workflow |
| --- | --- |
| ![System architecture](Civic-Ledger-AI/docs/images/architecture.png) | ![Application workflow](Civic-Ledger-AI/docs/images/system-workflow.png) |

| AI review workflow | Data flow |
| --- | --- |
| ![AI workflow](Civic-Ledger-AI/docs/images/ai-workflow.png) | ![Data flow](Civic-Ledger-AI/docs/images/data-flow.png) |

---

## Overview

Public institutions record budgets, spending, procurement, and project delivery across
disconnected spreadsheets and line-of-business systems. The result is slow reporting,
limited cross-checks, and public information that is difficult to interpret. At the same
time, oversight teams need traceable, explainable signals rather than opaque scores.

CIVIC-LEDGER-AI demonstrates one coherent approach:

- A **single financial system of record** with migration-owned schema and auditable state
  transitions.
- **Role-based access control** that separates finance, department, procurement, audit,
  and public access.
- **Explainable AI review signals** for unusual spending, duplicate payments, procurement
  risk, project cost risk, and budget forecasting.
- A **public portal** that publishes only approved, non-sensitive aggregates and documents.
- **Container-first delivery** so any reviewer can run the complete system locally.

The project is intentionally a modular monolith with an isolated analytics service: it
prioritises transaction integrity, auditability, and reproducibility over distributed-system
complexity.

## Problem statement

- Budget and expenditure data are fragmented across departments and formats.
- Procurement, contract, and payment records are difficult to reconcile.
- Audit evidence is gathered late, manually, and without consistent provenance.
- Public reporting is often delayed, aggregate-only, or published without clear caveats.
- Analytics prototypes frequently produce findings that cannot be traced or reviewed.

## Objectives

1. Model the complete budget-to-payment lifecycle with explicit, enforceable states.
2. Preserve an append-style audit trail for every material mutation.
3. Apply role-based authorisation at the API boundary, not only in the UI.
4. Add AI-assisted review signals with visible model versions, factors, and disclaimers.
5. Publish a public view without exposing internal identifiers, notes, or unreviewed alerts.
6. Ship reproducible tests, builds, and a one-command Docker Compose environment.

## Proposed solution

CIVIC-LEDGER-AI delivers a four-layer architecture:

1. **React dashboard and public portal** served by nginx, with `/api` reverse proxying.
2. **Spring Boot backend** implementing authentication, domain rules, persistence, metrics,
   and AI orchestration.
3. **FastAPI analytics service** providing deterministic anomaly, duplicate, forecast,
   procurement, project-risk, and narrative models.
4. **PostgreSQL 16** as the system of record, with Flyway migrations and Hibernate schema
   validation. Redis is provisioned as an extension point.

## Core features

| Domain | Capabilities |
| --- | --- |
| Budgets | Departmental budgets, allocations, submit/approve/reject workflow, revision requests and decisions, utilisation metrics |
| Expenditure | Spending capture linked to department, fiscal year, allocation, vendor, and project; category and monthly aggregates |
| Payments | Vendor payments, contract/procurement references, invoice tracking, paid totals, duplicate-invoice corroboration |
| Procurement | Procurements, tenders, bids, bid evaluation, award, contracts, vendor qualification and status management |
| Projects | Public projects, approved budget, linked spend, utilisation, milestones, progress tracking |
| AI review signals | Isolation Forest + robust z-score spending anomalies, duplicate payment rules, procurement screening, project cost-risk probability, OLS budget forecast, deterministic narrative summary |
| Audit | Audit cases, findings, severity, status updates, amount-at-risk aggregation, append-style audit log |
| Analytics | Executive KPIs, department/category/monthly spend, 3D department view, forecast, AI narrative brief |
| Public portal | Published budgets, spend, departments, projects, tenders, and reports with no login |
| Security | JWT authentication, explicit role checks, public/internal API separation, CORS configuration, validation and error mapping |
| Operations | Docker Compose, health checks, startup ordering, configurable host ports, smoke tests, test runner |

## Technology stack

| Layer | Technology | Role |
| --- | --- | --- |
| Frontend | React 18, TypeScript 5.6, Vite 5, React Router 6 | Dashboard, public portal, routing and UI state |
| Visualisation | Recharts 2, Three.js | Charts and the 3D department view |
| Styling | Custom CSS | Responsive design system without a UI framework |
| Backend | Java 21, Spring Boot 3.3.5, Spring Security, Spring Data JPA | REST API, domain rules, security, persistence |
| Database | PostgreSQL 16, Flyway | System of record, migration-owned schema |
| Cache | Redis 7 | Provisioned cache/session extension point (not on the current critical path) |
| AI service | Python 3.12, FastAPI, scikit-learn, NumPy, pandas | Deterministic models and analytics API |
| Auth | JWT (HMAC-SHA-256, jjwt 0.12.6) | Stateless bearer authentication |
| Delivery | Docker, Docker Compose, nginx | Reproducible multi-container deployment |
| Testing | JUnit 5/Maven, pytest, TypeScript/Vite build | Unit and build verification |

## Key capabilities

- **End-to-end lifecycle:** budgets → allocations → expenditures → payments → procurement →
  contracts → projects → audit → public reporting.
- **Role-aware API:** internal endpoints reject the `PUBLIC` role with `403`; the public
  portal is a separate, read-only contract.
- **Idempotent detection:** re-running anomaly detection does not duplicate alerts.
- **Explainability:** alerts include factors, severity, model version, and a review workflow
  with recorded decisions.
- **Financial precision:** `BigDecimal` / `NUMERIC(19,4)` money handling with explicit
  rounding rules.
- **Reproducibility:** deterministic seed data (seed 42), synthetic labels, and documented
  verification commands.

## System architecture

![System architecture](Civic-Ledger-AI/docs/images/architecture.png)

```text
Browser
  │
  ▼
frontend (React + nginx :80 / host :3000)
  │  /api/* reverse proxy
  ▼
backend (Spring Boot :8080)
  ├── PostgreSQL 16  system of record + Flyway
  ├── Redis 7        provisioned extension point
  └── ai-service (FastAPI :8000)
        └── /data volume  model metadata and inference history
```

Detailed design: [architecture](Civic-Ledger-AI/docs/ARCHITECTURE.md) ·
[system design](Civic-Ledger-AI/docs/SYSTEM_DESIGN.md) ·
[data flow](Civic-Ledger-AI/docs/DATA_FLOW.md) ·
[deployment architecture](Civic-Ledger-AI/docs/images/deployment-architecture.png).

## Project highlights

- 21-table relational schema with explicit constraints, indexes, and Flyway ownership.
- 88 Java source files, 31 frontend TypeScript files, and a separate Python analytics service.
- Five healthy containers with dependency-aware health checks and host-port overrides.
- Automated backend unit tests, AI tests, production frontend build, API smoke tests, and a
  headless-browser route check.
- Documented AI limitations, synthetic-data caveats, and governance recommendations.

## Quick start

Prerequisites: Docker Desktop with Compose v2. No local Java, Node, or Python installation
is required for the Compose path.

```powershell
cd Civic-Ledger-AI
Copy-Item .env.example .env   # optional; development defaults are built in
docker compose up --build
```

Wait for the health checks, then open **http://localhost:3000**.

| Service | Default URL |
| --- | --- |
| Frontend | http://localhost:3000 |
| Backend API | http://localhost:8080/api |
| AI service | http://localhost:8000 |
| PostgreSQL | localhost:5432 |
| Redis | localhost:6379 |

If a default host port is occupied, override only the host mapping:

```powershell
$env:POSTGRES_HOST_PORT="55433"
$env:BACKEND_HOST_PORT="18081"
docker compose up -d
```

### Demo accounts

Password for every seeded account: `Password123!`

| Username | Role | Primary screens |
| --- | --- | --- |
| `admin` | FINANCE_ADMIN | All modules |
| `dept.officer` | DEPARTMENT_OFFICER | Budgets, expenditures, projects |
| `procurement` | PROCUREMENT_OFFICER | Procurement, vendors, anomalies |
| `auditor` | AUDITOR | Audit, anomalies, analytics |
| `public` | PUBLIC | Public portal only |

Seed data covers FY2025 (closed) and FY2026 (open) with 6 departments, budgets,
expenditures, payments, procurements, tenders, bids, contracts, projects, audit cases, and
public reports. Anomaly alerts start empty by design: open **Anomalies** and run detection.

> Demo credentials and the development JWT secret exist only for local evaluation. Change
> every secret and disable the seeder before any shared deployment.

## Documentation

| Document | Purpose |
| --- | --- |
| [Complete technical README](Civic-Ledger-AI/README.md) | Full engineering guide: modules, architecture, workflows, operations |
| [Architecture](Civic-Ledger-AI/docs/ARCHITECTURE.md) | Components, request flow, security, AI contract, trade-offs |
| [System design](Civic-Ledger-AI/docs/SYSTEM_DESIGN.md) | Module design, transaction boundaries, state machines |
| [Data flow](Civic-Ledger-AI/docs/DATA_FLOW.md) | Input-to-report flows and audit propagation |
| [Data model](Civic-Ledger-AI/docs/DATA_MODEL.md) | 21-table schema, relationships, invariants |
| [API documentation](Civic-Ledger-AI/docs/API_DOCUMENTATION.md) | Routes, payloads, roles, errors |
| [Financial calculations](Civic-Ledger-AI/docs/FINANCIAL_CALCULATIONS.md) | Budget, utilisation, payment and forecast rules |
| [AI evaluation](Civic-Ledger-AI/docs/AI_EVALUATION.md) | Models, methods, metrics, limitations, governance |
| [Installation](Civic-Ledger-AI/docs/INSTALLATION.md) | Prerequisites, configuration, step-by-step setup |
| [Deployment](Civic-Ledger-AI/docs/DEPLOYMENT.md) | Operations, troubleshooting, hardening |
| [Verification](Civic-Ledger-AI/docs/VERIFICATION.md) | Executed tests, runtime checks, known warnings |

## Author

**N J Bala Manikantan**

- GitHub: [@Njbalamani](https://github.com/Njbalamani)
- Repository: [Njbalamani/CIVIC-LEDGER-AI](https://github.com/Njbalamani/CIVIC-LEDGER-AI)

## License

Released under the [MIT License](LICENSE).

Copyright (c) 2026 N J Bala Manikantan.
