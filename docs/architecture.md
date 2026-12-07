# Gerenciador — arquitetura integrada / Integrated architecture

DEC-013. Candidate based on PR #9 `6a223d56fcddcbebd7fcaafb3d49ebac8686e8c1` with changes from independent PR #7 `116ebc86f7f186c9b57af6ac98a8941d47b89449` reapplied on a new branch, not merged into the default branch.

```mermaid
flowchart LR
    Browser -->|HTTP forms| Security[SecurityFilterChain / CSRF]
    Security --> Controller[ClienteController]
    Controller -->|Model| View[Thymeleaf]
    View --> Browser
    Controller --> Service[ClienteService]
    Service --> Repo[ClienteRepository / Spring Data JPA]
    Repo --> DB[(PostgreSQL)]
    Flyway -->|V1 migration| DB
```

- Browser mutations use POST and framework CSRF; name and email are validated before persistence. Existing anonymous UI is retained; no authentication or ownership guarantee.
- Flyway migrates a fresh schema; existing schemas require explicit human-reviewed adoption. Hibernate validates rather than mutates schema.
- Security configuration is servlet-only to preserve the non-web PostgreSQL test contexts. No runtime security bypass is added to the browser UI.
- H2 smoke, MVC security and two disposable PostgreSQL tests are explicitly selected in CI, because Maven Surefire does not run *IT by default. Tests use synthetic data and an offline loopback-only namespace. CI results are recorded separately.
- No new production database, credentials, deployment or automatic baseline. See [ADR 0001](adr/0001-versioned-database-schema.md), [MVC baseline](mvc-security-baseline.md) and [PostgreSQL integration](postgresql-integration.md).
- Platform modernization and dependency audit are proposed in a separate revision; see [modernization](dependency-modernization.md). No claim that the current dependency graph is secure.

## HTTP → PostgreSQL validation

PostgreSqlHttpIT starts a real servlet server on a random loopback port and a disposable PostgreSQL instance. A JDK HTTP client uses rendered Thymeleaf CSRF tokens and session cookies; verifies rejected missing/invalid tokens and invalid inputs without persistence, then creates, reads, edits and deletes a synthetic customer against the migrated database. GET deletion is forbidden by the method mapping. No mock service, production data or public port. This validates the complete local MVC path but does not add authentication or authorization by identity. See exact-SHA CI for results.
