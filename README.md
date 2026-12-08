# Secure FinTech Audit-Logged REST API

A **security-first Java 17 & Spring Boot 3 REST API** built to demonstrate how authentication, authorization, brute-force protection, and tamper-evident audit logging are engineered directly into backend services.

## Security-by-Design Features

- **Stateless JWT Authentication & BCrypt Hashing:** Passwords are salted and hashed with BCrypt (strength 12); sessions use HS256-signed JWTs via Spring Security 6 (`SessionCreationPolicy.STATELESS`).
- **Role-Based Access Control (RBAC):** Least-privilege self-registration (`USER`) with method-level `@PreAuthorize` enforcement restricting audit endpoints to `AUDITOR` and `ADMIN` roles.
- **Sliding-Window Login Rate Limiter:** Custom per-IP servlet filter (`RateLimitFilter`) blocks excessive login bursts (>5 attempts / 60s) with `429 Too Many Requests` and a `Retry-After` header.
- **Tamper-Evident SHA-256 Hash-Chained Audit Trail:** Every account creation, login (success or failure), and financial transaction appends an immutable audit record linked to the previous record's SHA-256 hash. Any direct database tampering is flagged by `GET /api/v1/audit/verify`.
- **Safe Money & Validation Handling:** Uses `BigDecimal` (never `double`), Jakarta Bean Validation (`@Valid`), idempotency keys to prevent duplicate transactions, strict security headers (CSP, `X-Frame-Options: DENY`), and sanitized error responses with no stack-trace leakage.

## API Endpoints

| Method | Endpoint | Access | Purpose |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/health` | Public | Service health check |
| `POST` | `/api/v1/auth/register` | Public | Create least-privilege `USER` account + return JWT |
| `POST` | `/api/v1/auth/login` | Public (Rate-Limited) | Authenticate user + return JWT (logs both success & failure) |
| `POST` | `/api/v1/transactions` | Authenticated | Create validated, idempotent financial transaction + audit record |
| `GET` | `/api/v1/transactions/my` | Authenticated | Fetch caller's own transaction history |
| `GET` | `/api/v1/audit/logs` | `AUDITOR` / `ADMIN` | Inspect full append-only security audit log |
| `GET` | `/api/v1/audit/verify` | `AUDITOR` / `ADMIN` | Recompute and verify SHA-256 hash chain integrity |

## Quick Start (Zero External Database Needed)

Runs out of the box with an in-memory H2 SQL database (PostgreSQL compatibility mode). Requires **Java 17+** and **Maven 3.9+**.

```bash
# 1. Run automated JUnit 5 + MockMvc security & integration tests
mvn test

# 2. Start the API server locally on http://localhost:8080
mvn spring-boot:run
```

To run against PostgreSQL in production:
```bash
export JWT_SECRET="your-strong-32-plus-byte-secret-key"
export DB_URL="jdbc:postgresql://localhost:5432/fintech_audit"
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```
