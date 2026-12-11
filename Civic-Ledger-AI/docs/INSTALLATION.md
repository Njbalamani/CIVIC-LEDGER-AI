# Installation

This guide installs and runs the complete CIVIC-LEDGER-AI demonstration stack.

## 1. Prerequisites

### Required

- Docker Desktop 4.x with Compose v2 (Linux containers).
- At least 4 GB of RAM available to Docker.
- Free host ports: 3000, 8080, 8000, 5432, and 6379 (or overrides).
- A supported shell: PowerShell, Bash, or equivalent.

### Optional for non-Compose development

- Java 21 and Maven 3.9 (or use the Docker Maven image).
- Node.js 20+ and npm.
- Python 3.12 with `venv` and `pip`.
- PostgreSQL 16 and Redis 7 if running without Compose.

No local Java, Node, Python, or Maven installation is required for the Compose path.

## 2. Obtain the code

```powershell
git clone https://github.com/Njbalamani/CIVIC-LEDGER-AI.git
cd CIVIC-LEDGER-AI/Civic-Ledger-AI
```

If you already have the project locally, enter the application directory that contains
`docker-compose.yml`.

## 3. Configure the environment

The stack runs with development defaults. To customise, copy the example file:

```powershell
Copy-Item .env.example .env
```

Key settings:

| Variable | Default | Notes |
| --- | --- | --- |
| `POSTGRES_DB` | `civicledger` | Database name |
| `POSTGRES_USER` | `civicledger` | Database user |
| `POSTGRES_PASSWORD` | `civicledger_dev_password` | Change before sharing |
| `JWT_SECRET` | development string | Replace with a long random secret |
| `JWT_EXPIRATION_MS` | `86400000` | 24 hours |
| `SEED_DATA` | `true` | Load synthetic demo data |
| `POSTGRES_HOST_PORT` | `5432` | Host mapping only |
| `REDIS_HOST_PORT` | `6379` | Host mapping only |
| `AI_HOST_PORT` | `8000` | Host mapping only |
| `BACKEND_HOST_PORT` | `8080` | Host mapping only |
| `FRONTEND_HOST_PORT` | `3000` | Host mapping only |

Important:

- `.env` is ignored by Git. Never commit real credentials.
- Container-to-container URLs are fixed; host-port overrides do not change internal
  networking.
- The example secret and demo passwords are for local evaluation only.

## 4. Start the stack

```powershell
docker compose up --build -d
```

The first build downloads Maven, PyPI, and npm dependencies and can take several minutes.
Subsequent builds use cached layers and named volumes.

Check status:

```powershell
docker compose ps
```

Expected services:

| Service | State | Port |
| --- | --- | --- |
| `civicledger-postgres-1` | healthy | 5432 |
| `civicledger-redis-1` | healthy | 6379 |
| `civicledger-ai-service-1` | healthy | 8000 |
| `civicledger-backend-1` | healthy | 8080 |
| `civicledger-frontend-1` | up | 3000 |

Startup order is enforced by health checks.

## 5. Handle port conflicts

If a host port is occupied, override only the host side:

```powershell
$env:POSTGRES_HOST_PORT="55433"
$env:BACKEND_HOST_PORT="18081"
docker compose up -d
```

Then use:

- UI: `http://localhost:3000`
- API: `http://localhost:18081/api`
- AI: `http://localhost:8000`

The frontend proxies `/api` internally, so it does not need to know about the backend host
port.

## 6. Verify the installation

```powershell
# Public endpoint
Invoke-RestMethod http://localhost:8080/api/public/overview

# Login
$body = '{"username":"admin","password":"Password123!"}'
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
  -ContentType 'application/json' -Body $body
$headers = @{ Authorization = "Bearer $($login.token)" }
Invoke-RestMethod http://localhost:8080/api/analytics/overview -Headers $headers
```

Or run the provided smoke test:

```powershell
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080
```

Open `http://localhost:3000`, log in as `admin` / `Password123!`, then open **Anomalies** and
run detection. Alerts intentionally start empty.

## 7. First-run behaviour

1. PostgreSQL initialises the database.
2. Flyway applies `V1__init.sql`.
3. Hibernate validates the entity model against the schema.
4. The backend seeds synthetic data if the department table is empty.
5. The AI service trains deterministic models and writes metadata to `/data`.
6. The frontend serves the SPA and proxies `/api`.

The seed includes FY2025 (closed) and FY2026 (open), 6 departments, budgets, expenditures,
payments, procurements, tenders, bids, contracts, projects, audit cases, and public reports.

## 8. Stop, reset, and remove

```powershell
docker compose stop        # stop containers
docker compose down        # remove containers, keep data volumes
docker compose down -v     # remove containers and data volumes
docker compose down --rmi local  # also remove locally built images
```

Reset to a pristine demo:

```powershell
docker compose down -v
docker compose up -d --build
```

## 9. Local development without Compose

### AI service

```powershell
cd ai-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

### Frontend

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

The Vite dev server runs on `http://localhost:5173` and proxies `/api` to
`http://localhost:8080` by default.

### Backend

Point the application at PostgreSQL, Redis, and the AI service:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/civicledger"
$env:DB_USERNAME="civicledger"
$env:DB_PASSWORD="civicledger_dev_password"
$env:REDIS_HOST="localhost"
$env:REDIS_PORT="6379"
$env:AI_BASE_URL="http://localhost:8000"
```

Then run `gov.civicledger.CivicLedgerApplication` from `backend/` with Maven or an IDE.

## 10. Next steps

- [Deployment and operations](DEPLOYMENT.md)
- [API documentation](API_DOCUMENTATION.md)
- [Verification report](VERIFICATION.md)
- [Troubleshooting](DEPLOYMENT.md#troubleshooting)
