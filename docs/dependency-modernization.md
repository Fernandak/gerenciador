# GE-04 — Platform modernization (proposed)

DEC-013. Base PR #10 `d085ed54dff176a2f7f1d1927fa33dbfb6c1d311`; baseline Maven coordinates extracted from the exact-SHA CI dependency tree ([run](https://github.com/Fernandak/gerenciador/actions/runs/47924017065)). Java 17 retained. Spring Boot 4.0.10 chosen to align with the portfolio's existing validated platform line, not a claim of newest release. Boot modular starters for MVC, security tests and Flyway; JUnit 6 compatible launcher; replace removed MockBean with MockitoBean. DevTools removed from runtime dependency graph. Existing PostgreSQL fixtures, Flyway V1 and security tests retained.

References: [Boot 4 managed coordinates](https://docs.spring.io/spring-boot/4.0/appendix/dependency-versions/coordinates.html), [Boot testing](https://docs.spring.io/spring-boot/4.0/reference/testing/spring-boot-applications.html).

CI uses exact SHA, disposable Maven resolution, sanitized offline loopback-only tests; OSV queries only public Maven coordinates. A match is an advisory requiring triage, not evidence of exploitability. No matches do not prove absence of vulnerabilities. JDK, operating system, embedded PostgreSQL native binaries, build plugins and shaded internals are outside Maven coordinate audit. Production schema adoption and backup remain human-controlled. No merge or deployment.
