#!/usr/bin/env bash
# Creates the initial backlog for forge-playground-java on GitHub.
# Run from the repository folder after `gh auth login` and pushing the repo.
set -euo pipefail

REPO="$(gh repo view --json nameWithOwner -q .nameWithOwner)"
echo "Creating labels and issues in $REPO"

gh label create bug         --color d73a4a --description "Something is not working"   --force
gh label create enhancement --color a2eeef --description "New feature or request"      --force
gh label create tests       --color 0e8a16 --description "Test coverage"               --force
gh label create refactor    --color fbca04 --description "Structure, no behavior change" --force
gh label create security    --color b60205 --description "Security hardening"          --force
gh label create forge       --color 5319e7 --description "Ready for Forge to pick up"   --force

issue() {  # issue <title> <labels> <body>
  gh issue create --title "$1" --label "$2" --body "$3"
}

issue "Lost update on concurrent PUT: add optimistic locking" "bug" "$(cat <<'EOF'
## Problem
Two clients edit the same to-do. The second `PUT` silently overwrites the first (last write wins), and no one is told.

## Acceptance criteria
- AC-1: Given a to-do at version 1, when a client PUTs with version 1, then it is updated and the response carries version 2.
- AC-2: Given a to-do at version 2, when a client PUTs with version 1, then the response is 409 Conflict and the to-do is unchanged.
- AC-3: Every to-do response includes its current `version`.

## Notes
Use JPA `@Version`. Map `ObjectOptimisticLockingFailureException` to 409. Depends on the service layer issue.
EOF
)"

issue "Add PATCH /todos/{id} for partial updates" "enhancement" "$(cat <<'EOF'
## Problem
To mark a to-do as done, clients must resend the whole to-do via PUT.

## Acceptance criteria
- AC-1: Given a to-do titled "A", when PATCH sends `{"done": true}`, then done is true and the title is still "A".
- AC-2: When PATCH sends `{"title": "B"}`, then the title is "B" and done is unchanged.
- AC-3: When PATCH sends a blank title, then the response is 400 and nothing changes.
- AC-4: When PATCH targets a missing id, then the response is 404.
- AC-5: PATCH honors the optimistic-locking version (409 on a stale version).

## Notes
Use a separate request record with nullable types (`String title`, `Boolean done`) so absent fields mean "unchanged".
EOF
)"

issue "Test input validation edge cases" "tests" "$(cat <<'EOF'
## Problem
Only the blank-title case is tested. Other validation behaviors are unverified and some may be bugs.

## Acceptance criteria
- AC-1: A 200-character title is accepted (201).
- AC-2: A 201-character title is rejected (400).
- AC-3: A body with no `title` field is rejected (400).
- AC-4: A body with no `done` field creates a to-do with `done: false`.
- AC-5: Malformed JSON returns 400, not 500.
- AC-6: `GET /todos/abc` returns 400, not 500.
- AC-7: `GET /todos` on an empty database returns 200 and `[]`.

## Notes
Build request JSON with Jackson's ObjectMapper, not string concatenation. If a test reveals a bug, fix it in the same PR.
EOF
)"

issue "Restructure into layered packages" "refactor" "$(cat <<'EOF'
## Problem
All classes live in one `todo` package. Team convention is package-by-layer.

## Acceptance criteria
- AC-1: Classes are organized as `controller`, `service`, `repository`, `dto` and `entity` packages under `dev.forge.playground`.
- AC-2: All existing tests pass unchanged in behavior.
- AC-3: No public API (paths, request or response shapes) changes.

## Notes
Pure refactor. Do this together with, or right after, the service layer issue.
EOF
)"

issue "Introduce TodoService; controllers must not access repositories" "refactor" "$(cat <<'EOF'
## Problem
`TodoController` calls `TodoRepository` directly and owns `@Transactional`. Business logic belongs in a service.

## Acceptance criteria
- AC-1: A `TodoService` holds all business logic (find-or-404, create, update, delete) and the transactions.
- AC-2: `TodoController` depends only on `TodoService` and DTOs.
- AC-3: An ArchUnit test fails the build if any class ending in `Controller` depends on a class ending in `Repository`.
- AC-4: All existing tests pass.

## Notes
Add `com.tngtech.archunit:archunit-junit5` as a test dependency.
EOF
)"

issue "Consistent ProblemDetail error responses" "enhancement" "$(cat <<'EOF'
## Problem
404, 400 and 500 responses have different JSON shapes, which makes clients fragile.

## Acceptance criteria
- AC-1: All error responses use RFC 9457 ProblemDetail (`type`, `title`, `status`, `detail`, `instance`) with content type `application/problem+json`.
- AC-2: Validation errors list each invalid field and its message.
- AC-3: Unexpected exceptions return 500 ProblemDetail without stack traces or internal class names.

## Notes
Enable `spring.mvc.problemdetails.enabled=true` and add a `@RestControllerAdvice` for custom cases.
EOF
)"

issue "Paginate GET /todos" "enhancement" "$(cat <<'EOF'
## Problem
`GET /todos` returns every row, which does not scale.

## Acceptance criteria
- AC-1: `GET /todos?page=0&size=20` returns at most 20 items plus page metadata (page, size, totalElements, totalPages).
- AC-2: Default page size is 20; maximum page size is 100 (larger requests are capped).
- AC-3: Results stay ordered by id.

## Notes
Use Spring Data `Pageable`. Keep the response shape stable and document it in the README.
EOF
)"

issue "Use Postgres with Flyway migrations instead of in-memory H2" "enhancement" "$(cat <<'EOF'
## Problem
Data is lost on every restart, and the schema is auto-generated by Hibernate.

## Acceptance criteria
- AC-1: The app runs against Postgres in normal operation (configured by environment variables).
- AC-2: The schema is created by a Flyway migration `V1__create_todos.sql`; Hibernate `ddl-auto` is `validate`.
- AC-3: Tests run against a real Postgres via Testcontainers.
- AC-4: A `docker-compose.yml` starts the app plus Postgres for local use.

## Notes
Keep H2 only if needed for a fast test profile; production config must never use it.
EOF
)"

issue "Remove or lock down the H2 console" "security" "$(cat <<'EOF'
## Problem
The `spring-boot-h2console` dependency was added by Spring Initializr. If enabled outside development, it exposes a database admin UI.

## Acceptance criteria
- AC-1: The H2 console is not reachable in the default profile (a request to `/h2-console` returns 404).
- AC-2: If kept for development, it is enabled only in a `dev` profile and documented as such.
- AC-3: A test asserts that `/h2-console` is not available in the default profile.

## Notes
Simplest fix: remove the dependency once the Postgres issue lands.
EOF
)"

echo "Done. Open them with: gh issue list"
