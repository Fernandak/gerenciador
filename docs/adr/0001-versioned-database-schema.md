# ADR 0001 — Versioned database schema

Status: proposed for review. DEC-013, GE-06/GE-08, refs #4.

## Context

The current Spring MVC application uses controllers, service, JPA repository and PostgreSQL. Hibernate schema update is convenient in development but does not produce an explicit, reviewable migration history.

## Decision

Use Flyway with SQL migrations under src/main/resources/db/migration. Spring Boot manages the Flyway versions. Hibernate validates rather than mutates the schema. Disable automatic baseline and Flyway clean. V1 reflects the existing Cliente model (identity bigint primary key, nullable varchar(255) name and email); it deliberately does not introduce unreviewed constraints or transform records. Existing databases must not be silently adopted.

## Adoption and rollback

- New empty databases: Flyway runs V1, then Hibernate validates the schema.
- Existing databases: **stop** before migration. An authorized operator must inspect schema (table names, column types, identity/default, primary key, lengths, constraints, schemas and existing migration history), take a verified backup, and rehearse against a disposable copy. Baseline at version 1 only if the schema demonstrably matches V1; use the approved operator workflow, never baseline-on-migrate. A mismatched schema requires a separately reviewed migration plan. Never use clean.
- Rollback: before merge, abandon the PR. After authorized deployment, do not automatically drop tables or erase migration history; restore an approved tested backup if necessary or use a reviewed forward corrective migration. The prior application may be compatible with V1, but verify against a disposable copy. No production rollback is claimed.
- V1 becomes immutable once applied. Add subsequent migrations for future changes rather than rewriting V1.

## Architecture and alternatives

Thymeleaf -> MVC controller -> service -> JPA repository -> PostgreSQL. Flyway runs schema migrations during startup before JPA validation. Keep existing MVC design; reject automatic Hibernate update for managed environments. Manual untracked SQL is less reproducible.

## Verification scope

Fresh disposable PostgreSQL CRUD and migration-history test; synthetic existing schema with preserved records, explicit baseline required; H2 smoke test is kept separate with Flyway disabled. Run the PostgreSQL ITs only in an isolated, non-root namespace with loopback and no production credentials. No actual existing deployment, backup/restore, schema drift, full CI, CVE or combined PR #7 result is asserted.

## Follow-up: disposable logical recovery rehearsal

The GE-06 candidate adds a test that migrates a disposable source PostgreSQL, inserts synthetic rows, produces a custom-format archive with `pg_dump`, restores it with `pg_restore` into a second isolated PostgreSQL instance, validates the Flyway history and starts the application against the restored database. It asserts original data, identity sequence continuity and source isolation. Both instances are created inside the test on dynamic loopback ports. The archive and tool output live in JUnit temporary storage; no production data or credentials are used. The existing CI selects `PostgreSqlMigrationIT` explicitly and runs in an offline network namespace. Local reproduction requires PostgreSQL client tools (`pg_dump` and `pg_restore`) compatible with the embedded server, on PATH; a missing tool or incompatible restore fails rather than skips the test. The Ubuntu 24.04 hosted runner documents PostgreSQL client availability. This rehearsal excludes roles, privileges, cluster-wide objects, PITR and disaster-recovery timings; it is not proof of restoration of a live database. Production adoption and rollback still require separate authorization and a verified environment-specific backup. CI result must be verified at the candidate SHA before treating this test as passed.
