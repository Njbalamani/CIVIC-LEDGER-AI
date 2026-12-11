# Security Policy

## Supported versions

| Version | Supported |
| --- | --- |
| 1.x | Security fixes accepted |

This is a demonstration project and is not certified for production government use.

## Reporting a vulnerability

Please do not open a public issue for security problems. Use GitHub's private vulnerability
reporting (Security Advisories) on the repository:

<https://github.com/Njbalamani/CIVIC-LEDGER-AI/security/advisories/new>

Include:

- A description of the issue and affected route/component.
- Reproduction steps or a proof of concept using synthetic data only.
- The potential impact and any suggested mitigation.
- Your environment and the commit tested.

Do not include real credentials, personal data, or real public-finance records.

## Disclosure

Maintainers will acknowledge the report, investigate, and coordinate a fix and disclosure
timeline. Please allow reasonable time before public disclosure.

## Baseline security model

- JWT bearer authentication with HMAC-SHA-256; tokens expire after 24 hours by default.
- BCrypt password hashing.
- Controller-level role checks for internal endpoints; the `PUBLIC` role is denied.
- The public portal is a separate, read-only contract.
- Validation and error mapping avoid leaking internal exception details.
- `.env` files and local secrets are ignored by Git.

## Deployment responsibilities

The Compose configuration is not production-hardened. Operators must provide TLS, managed
secrets, rate limiting, account lockout, token revocation, monitoring, backups, restricted
network access, and a hardened database. Replace the development JWT secret, database
password, and demo accounts before any shared deployment. Disable the synthetic seeder for
any non-demo environment.
