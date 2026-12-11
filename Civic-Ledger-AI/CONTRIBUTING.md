# Contributing

Thank you for considering a contribution to CIVIC-LEDGER-AI.

## Scope

This is a demonstration platform for public-finance transparency. Contributions should keep
the system reproducible, auditable, and honest about its synthetic data and AI limitations.
Do not add real public-funds, personal, or confidential data to the repository, tests,
screenshots, or issues.

## Before you start

- Read the [technical README](README.md) and [architecture](docs/ARCHITECTURE.md).
- Check existing issues and discussions to avoid duplicate work.
- For security vulnerabilities, follow [SECURITY.md](SECURITY.md) instead of opening a
  public issue.

## Development workflow

1. Create a focused branch from `main`.
2. Make the smallest coherent change.
3. Add or update tests where behaviour changes.
4. Run the available checks (see below).
5. Update documentation if the API, schema, configuration, or workflow changes.
6. Open a pull request with a clear description of the problem and the change.

## Checks

```powershell
# Backend unit tests
docker run --rm -v "D:/CivicLedger-AI/Civic-Ledger-AI/backend:/workspace" -v civicledger_m2:/root/.m2 `
  -w /workspace maven:3.9-eclipse-temurin-21 mvn -B test

# AI tests
cd ai-service
python -m pytest -q

# Frontend typecheck and production build
cd frontend
npm.cmd install
npm.cmd run build

# Full stack smoke (after docker compose up -d)
./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080
```

Or run `./scripts/run-tests.ps1` for the combined test flow.

## Code conventions

- Backend: Java 21, constructor injection, DTO boundaries, `BigDecimal` for money,
  controller-level role annotations, audit entries for material mutations.
- Frontend: TypeScript with explicit types, shared API client, custom CSS, accessible
  labels, no unhandled promises.
- AI service: deterministic seeds, versioned models, explicit disclaimers, tests for every
  endpoint.
- SQL: schema changes only through new Flyway migrations; never edit an applied migration.
- Documentation: describe what is implemented, label proposals and limitations clearly.

## Commit messages

Use concise imperative messages, for example:

```text
feat: add pagination to expenditure list
fix: reject allocation above budget total
docs: clarify synthetic-data caveats
```

## Reporting issues

Include reproduction steps, expected and actual behaviour, environment details, and relevant
logs with secrets removed. Screenshots are welcome when they contain synthetic data only.

## License

By contributing, you agree that your contribution is licensed under the project's
[MIT License](LICENSE).
