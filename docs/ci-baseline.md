# Java CI baseline — GE-04/GE-07

This PR proposes a GitHub-hosted, read-only pull request workflow. No deployment, self-hosted runner, real credentials or application service is required. Actions are pinned to exact Git commits. Java 17 (Temurin) is configured; the runner Maven version is reported by its build output.

The Maven dependency cache and user home are disposable, and Maven Central is the only configured mirror. Dependency resolution and compilation occur before tests. The test phase uses offline Maven, a clean environment and a separate network namespace with loopback only. If network isolation is unavailable, the test phase fails closed; elevated namespace creation is allowed only in a disposable GitHub-hosted runner, and tests still execute as its unprivileged user.

Scope:
- .: complete current test suite

The dependency tree is a baseline inventory, not a CVE assessment. Dependency updates, advisory applicability, PostgreSQL compatibility and disposable database integration remain separate work. No branch-protection settings or required checks are changed. Human review of the exact PR head remains mandatory.
