# Deployment and operations

## Prerequisites

- Docker Desktop with Compose v2 (Linux containers).
- Free host ports or overrides (see below).
- No local Java, Maven, Node or Python installation is required for the Compose path.

## Configuration

Copy the example environment file if you want to customise values:

```powershell
Copy-Item .env.example .env
```

| Variable | Default | Purpose |
| -------- | ------- | ------- |
| `POSTGRES_DB` | `civicledger` | Database name |
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | `civicledger` / `civicledger_dev_password` | Database credentials |
| `JWT_SECRET` | development string | HMAC signing key; **change before sharing** |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24 h) |
| `SEED_DATA` | `true` | Seed the deterministic demo dataset |
| `POSTGRES_HOST_PORT` | `5432` | Host port for PostgreSQL |
| `REDIS_HOST_PORT` | `6379` | Host port for Redis |
| `AI_HOST_PORT` | `8000` | Host port for the AI service |
| `BACKEND_HOST_PORT` | `8080` | Host port for the backend |
| `FRONTEND_HOST_PORT` | `3000` | Host port for the frontend |

Container-to-container URLs are fixed (`postgres:5432`, `redis:6379`,
`ai-service:8000`, `backend:8080`); only host mappings change.

## Deploy

```powershell
docker compose up --build -d
docker compose ps
```

Startup order is enforced with health checks: PostgreSQL/Redis → AI → backend → frontend.
First startup applies Flyway and seeds data. The backend health endpoint is
`http://localhost:8080/actuator/health` (through nginx: `/api/actuator/health` is **not**
proxied; use the backend host port or container network).

If a host port is busy:

```powershell
$env:POSTGRES_HOST_PORT="55433"
$env:BACKEND_HOST_PORT="18081"
docker compose up -d
```

Then use `http://localhost:18081` for the API and keep the frontend at
`http://localhost:3000` (nginx proxies internally, so browser traffic still works).

## Verify

```powershell
docker compose ps                     # all services healthy/up
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080 -RunDetection
```

Open the UI, log in as `admin` / `Password123!`, visit **Anomalies** and run detection.
Anomaly alerts intentionally start empty so reviewers see the detection flow.

## Local (non-Compose) development

Run PostgreSQL, Redis and the AI service however you prefer, then point the backend at
them with environment variables:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/civicledger"
$env:DB_USERNAME="civicledger"
$env:DB_PASSWORD="civicledger_dev_password"
$env:AI_BASE_URL="http://localhost:8000"
# then run the Spring Boot app from backend/
```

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
npm.cmd run dev
```

The Vite dev server proxies `/api` to `http://localhost:8080` (configurable in
`vite.config.ts`).

## Operations

**Logs**

```powershell
docker compose logs -f backend
docker compose logs -f ai-service
```

**Restart one service**

```powershell
docker compose restart backend
```

**Reset the demo** (destroys all data volumes)

```powershell
docker compose down -v
docker compose up -d --build
```

**Backup / restore PostgreSQL**

```powershell
docker compose exec -T postgres pg_dump -U civicledger civicledger > civicledger.sql
Get-Content civicledger.sql | docker compose exec -T postgres psql -U civicledger -d civicledger
```

**Schema changes**

Add a new Flyway migration (`V2__...sql`); never edit an applied migration. The backend
runs with `ddl-auto=validate`, so entity/schema drift fails startup with a clear error.

## Troubleshooting

| Symptom | Likely cause | Fix |
| ------- | ------------ | --- |
| `Bind for 0.0.0.0:5432 failed: port is already allocated` | Another PostgreSQL/container uses the port | Set `POSTGRES_HOST_PORT`, `BACKEND_HOST_PORT`, etc. |
| Backend unhealthy | DB not ready, Flyway/entity mismatch, bad credentials | `docker compose logs backend`; confirm `DB_*` values |
| `409 AI service is currently unavailable` | AI container down or slow | Check `docker compose ps`, AI `/health`, network |
| Frontend loads but API calls 404/502 | Backend down or nginx proxy misconfigured | Check backend health and `frontend/nginx.conf` |
| `npm` not recognised on Windows | PowerShell shim issue | Use `npm.cmd` |
| No local Maven | Expected | Use the Docker maven command in the README |
| Seeded data missing | Existing volume with non-empty departments | Use `docker compose down -v` for a clean demo |

## Production hardening checklist

- Replace the JWT secret and database credentials with managed secrets.
- Put TLS in front of nginx/backend; restrict CORS origins.
- Add rate limiting, account lockout and token revocation.
- Disable or protect the demo seeder and demo accounts.
- Add pagination, retention/archiving and read replicas for reporting.
- Add centralised logs, metrics, alerting and backup automation.
- Revalidate AI models on authorised data; document approvals and monitoring.
- Never present synthetic or model-generated content as official findings.
