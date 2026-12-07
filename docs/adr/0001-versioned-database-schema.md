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
