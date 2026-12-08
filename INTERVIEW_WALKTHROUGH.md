# Project 3 Interview Walkthrough & Study Guide
## Secure FinTech Audit-Logged REST API (Java + Spring Boot)

Read this 10-minute guide before any Software Engineering, Backend, or Security Engineering interview (TraceLink, FinTech MNCs, Qualys, Securonix, Easebuzz).

### 1. 45-Second Pitch
> "I built a security-first Java 17 and Spring Boot 3 REST API for financial transactions where security is engineered into the backend rather than bolted on later. It implements stateless JWT authentication with BCrypt password hashing, role-based access control, a sliding-window rate limiter that stops login brute-forcing with HTTP 429, idempotent BigDecimal transactions, and a SHA-256 hash-chained audit trail with a verification endpoint that detects if anyone tampers with database logs. Everything is backed by JUnit 5 MockMvc integration tests, Docker, and GitHub Actions CI."

### 2. Top Interview Questions You Will Be Asked

1. **Why use `BigDecimal` instead of `double` for transaction amounts?**
   - Binary floating-point (`double`/`float`) cannot accurately represent decimal fractions like `0.10` or `0.20`, causing silent rounding errors in financial ledgers. `BigDecimal` gives exact decimal precision.
2. **What is an Idempotency Key and why does `POST /api/v1/transactions` require it?**
   - If a client's network drops and retries the exact same payment request, an idempotency key ensures the server returns the already-created transaction instead of charging the user twice.
3. **How does your hash-chained audit log catch tampering?**
   - Every `AuditLog` row stores the `previousHash` plus `entryHash = SHA-256(timestamp | actor | action | ip | details | previousHash)`. If someone edits or deletes a row directly in SQL, `GET /api/v1/audit/verify` recomputes the hashes from the genesis record and immediately reports the exact tampered record ID.
4. **Why does `AuthService.register()` ignore any role field and always assign `Role.USER`?**
   - To prevent **Mass Assignment / Privilege Escalation** (OWASP API Security). Public sign-up endpoints should never accept a `role` field from untrusted client JSON.
5. **Why return `"Invalid email or password"` instead of `"User not found"` on failed login?**
   - To prevent **Account Enumeration**, where an attacker probes which email addresses are registered.
6. **How does your `RateLimitFilter` work, and how would you scale it across multiple servers?**
   - Locally it uses a thread-safe `ConcurrentHashMap<String, Deque<Instant>>` sliding window per client IP. In a multi-instance cloud deployment, I would move the counter state to **Redis** (using a sliding-window sorted set or token bucket) or enforce rate limiting at an API Gateway.
