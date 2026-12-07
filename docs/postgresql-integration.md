# Disposable PostgreSQL integration — GE-04/GE-07

DEC-013, refs #3. Stacked on PR #6 at `ce633a3040932b84e99bfc4713273e1364488806`; no change to that head. This test validates the configured Spring/JPA/driver against a real temporary PostgreSQL process, not an H2 compatibility mode.

- Test-only dependency io.zonky.test:embedded-postgres:2.2.3 ([Maven Central](https://central.sonatype.com/artifact/io.zonky.test/embedded-postgres/2.2.3)); no production dependency or database configuration changes.
- Linux x86_64, non-root; the embedded server listens only on loopback at a dynamic port and is closed by try-with-resources. The application is non-web and uses explicit JDBC connection properties pointing only at that server. Trust authentication is confined to the disposable isolated database; never copy it into deployment configuration.
- Run separately after resolving dependencies from Maven Central with tests skipped, including the Surefire JUnit provider and launcher. Use a disposable Maven cache, home and JVM temporary directory. In a network namespace containing only loopback, as a non-root user: `mvn -o -Dtest=PostgreSqlCrudIT clean test`. The existing H2 suite remains available with `mvn -o clean test`.
- Checks database identity/version, valid JDBC connection, insert, generated ID, lookup, list, update, delete and absence after deletion, using synthetic fixtures.
- The IT suffix deliberately requires explicit selection; existing CI does not yet execute it. No production deployment, live database, credential rotation, CVE verdict or migration verification is claimed. Integration with PR #7 and a future migration PR still needs separate validation.

Dependency compatibility: the first isolated run failed before PostgreSQL startup (`NoSuchMethodError` in Commons Lang). Explicit test-scoped Commons Lang/IO/Compress/Codec versions align with the published embedded-postgres 2.2.3 POM. No production dependency upgrade or security verdict is implied; compare runtime dependency graphs before integration.
