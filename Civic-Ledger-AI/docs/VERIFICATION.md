# Verification report

Date: 2026-12-11. Environment: Windows, Docker Desktop 29.9.3 (Compose v2), Java 21 and
Maven 3.9 in containers, Node 24 / npm 11, Python 3.12.

## Automated checks

### Backend unit tests

```powershell
docker run --rm -v "D:/CivicLedger-AI/Civic-Ledger-AI/backend:/workspace" -v civicledger_m2:/root/.m2 `
  -w /workspace maven:3.9-eclipse-temurin-21 mvn -B test
```

Result: **BUILD SUCCESS**, 8 tests, 0 failures, 0 errors.

- `JwtServiceTest`: 4 tests (round-trip claims, short-secret derivation, tampered token
  rejection, expiration exposure).
- `MoneyTest`: 4 tests (null handling, scale/rounding, utilisation, addition).

### AI service tests

```powershell
cd ai-service
.\.venv\Scripts\python.exe -m pytest -q
```

Result: **9 passed** in ~7 s (2 benign warnings: scikit-learn solver option and a
starlette/anyio deprecation warning).

### Frontend build

```powershell
cd frontend
npm.cmd install --no-audit --no-fund
npm.cmd run build
```

Result: `tsc -b && vite build` succeeded; 2267 modules transformed. A chunk-size warning
reports a ~1.3 MB JS bundle (Three.js + Recharts). Non-blocking; production could add
manual chunks/lazy routes.

## Compose and runtime checks

`docker compose build` and `docker compose up -d` completed. All services reported
healthy/up:

| Service | Observed state |
| ------- | -------------- |
| postgres | Up (healthy), host port 55433 during verification |
| redis | Up (healthy), host port 6379 |
| ai-service | Up (healthy), host port 8000 |
| backend | Up (healthy), host port 18081 during verification |
| frontend | Up, host port 3000 |

Host ports 5432/8080 were occupied by an unrelated local project during verification, so
`POSTGRES_HOST_PORT=55433` and `BACKEND_HOST_PORT=18081` were used. Defaults remain
5432/8080.

Startup log confirms:

- Flyway validated and applied `V1__init` to an empty schema.
- Hibernate validated the entity model against the schema.
- Demo data present: 6 departments, FY2025 (closed) and FY2026 (open), 3 audit cases,
  public reports, procurements/tenders/bids/contracts, projects and anomalies triggers.
- AI startup trained models and served `/health` (`ok`), `/models` (6 models).

## API smoke matrix

| Check | Result |
| ----- | ------ |
| `POST /api/auth/login` wrong password | `401` |
| Login `admin` | `FINANCE_ADMIN` JWT issued |
| `GET /api/auth/me` | `admin / FINANCE_ADMIN` |
| `GET /api/public/overview` (no auth) | `200`, FY2026, 6 departments |
| `GET /api/analytics/overview` (admin) | `200`, budget 99,000,000.0000, open alerts 33 |
| `POST /api/analytics/forecast?year=2026` | `200`, model `ols-budget-v1.1.0` |
| `POST /api/analytics/summarize?year=2026` | `200`, keys `model_version, fiscal_year, summary, highlights, disclaimer` |
| `POST /api/analytics/procurement-analysis` | `200`, keys `model_version, findings, summary, disclaimer` |
| `POST /api/anomalies/detect?year=2026` first run | `created=33`, `skipped=1`, model `isoforest-robustz-v1.2.0` |
| Re-run detection (after fix) | `created=0`, `skipped=34` (idempotent) |
| `GET /api/anomalies` | 34 alerts total, 33 open; factors JSON present |
| `POST /api/anomalies/{id}/review` as auditor | `UNDER_REVIEW`, reviewer recorded, decision count 1 |
| `GET /api/audit-cases` as auditor | `200`, 3 cases (`OPEN`, `IN_PROGRESS`, `CLOSED`) |
| `GET /api/audit-log` as auditor | `200`, 8 entries |
| `GET /api/anomalies/models` | `200` (registry proxy) |
| Frontend `GET /` | `200`, SPA index |
| Frontend proxy `GET /api/public/overview` | `200`, same payload as backend |
| Browser smoke: `/portal`, login as admin, then `/`, `/budgets`, `/departments`, `/expenditures`, `/procurement`, `/anomalies`, `/projects`, `/audit`, `/portal` | All routes rendered; **0 page errors, 0 console errors** (headless Chrome 1440×1000) |
| `PUBLIC` → analytics/anomalies/budgets/expenditures/procurements/projects/vendors/audit | `403` for every internal route |
| `PUBLIC` → `/api/public/overview`, `/api/auth/me` | `200` |
| Unknown API route | `404` (was `500`, fixed) |

## Defects found and fixed during verification

1. Frontend TypeScript: `React.ReactNode` used without importing the `React` namespace in
   six pages; switched to `type ReactNode` imports.
2. `event.currentTarget.reset()` after `await` in `Budgets.tsx`; the form element is now
   captured before the async call.
3. `ProtectedRoute` passed children to a layout that renders an `Outlet`; corrected.
4. Frontend `.dockerignore` excluded `nginx.conf`; removed the exclusion.
5. Anomaly detection was not idempotent for vendor-level alerts (null expenditure id); the
   backend now checks `(alert_type, vendor_id)` before inserting.
6. `PUBLIC` accounts could read internal endpoints annotated `isAuthenticated`; internal
   controllers now require an internal role.
7. Unknown routes returned `500` through the generic handler; added 404 handling for
   `NoResourceFoundException` / `NoHandlerFoundException`.

## Known warnings and caveats

- Spring logs "Could not safely identify store assignment" for JPA repositories during
  Redis repository scanning. Harmless for this configuration; no Redis repositories are
  registered.
- scikit-learn emits `OptimizeWarning: Unknown solver options: iprint` from the logistic
  regression solver on the installed version. Model training and tests still pass.
- Vite reports a large bundle; acceptable for the demo.
- Recharts is on a deprecated 2.x line; the build works, but a future upgrade is advised.
- Model metrics are calculated on synthetic holdout data only; see
  [AI evaluation](AI_EVALUATION.md).
- Docker image builds download Maven/PyPI/npm dependencies; the Maven layer took ~19 min on
  first build in this environment and is cached afterwards.

## How to reproduce

```powershell
./scripts/run-tests.ps1
docker compose up -d --build
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080 -RunDetection
```

For a clean data state: `docker compose down -v` before `up`.
