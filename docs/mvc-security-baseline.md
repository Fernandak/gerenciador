# MVC security baseline — GE-02 / GE-03 / GE-05

DEC-013. Refs #2. Preserve the existing anonymous UI without claiming authentication or authorization. The browser UI must not be exposed as a production customer-management system until an access-control policy is implemented and reviewed.

- Deletion now uses POST at the existing path; GET does not mutate state. This is an intentional HTTP contract change for old links or clients. The Thymeleaf list renders a POST form instead.
- Spring Security CSRF protection stays enabled; Thymeleaf POST forms receive a CSRF token through the framework. Missing or invalid tokens must return 403 without calling the service.
- Name and email are mandatory, bounded to 255 characters; email must pass Bean Validation. Invalid data returns the form with field errors and does not call persistence. Existing form routes and valid save/delete redirect behavior are retained.
- No real customer data, database connection, deployment, or authentication implementation is included. MVC tests use synthetic fixtures and a mocked service.
- Separate existing PR #6 contains database externalization. Revalidate both changes together after approved integration, and validate ephemeral PostgreSQL separately. This PR does not address all domain-level validation, identity/ownership, or database constraints.
- Rollback only by abandoning this PR or a reviewed revert; do not reintroduce GET mutation or disable CSRF as an operational workaround.
