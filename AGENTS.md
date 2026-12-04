# AGENTS.md — shorter-url-quarkus

Backend repo: Quarkus REST API for URL shortening. Workspace workflow, gates,
and non-negotiable rules live in `../AGENTS.md`; read that file too. This file
adds only backend specifics.

## Stack

- Quarkus 3.40.1.1, Java 25 (`maven.compiler.release`), Maven wrapper.
- RESTEasy JSON-B, MongoDB Panache. Package root `dev.solocoding`.
- Testcontainers 1.21.4 for integration tests.
- Config: `src/main/resources/application.properties`.

## Commands

```bash
./mvnw test          # unit tests, no container
./mvnw verify        # unit + integration (Testcontainers)
./mvnw quarkus:dev   # dev mode on :8080, needs MongoDB
./mvnw package       # runner jar in target/
```

Local MongoDB before `quarkus:dev`:

```bash
podman run --name mongodb -d -p 27017:27017 docker.io/library/mongo
```

Use the fully qualified image name. Short names fail on Podman unless
`unqualified-search-registries` is configured. More detail in `README.md`.

## Contract

- The OpenAPI document is generated at build time into `docs/`
  (`openapi.yaml`, `openapi.json`). Never hand-edit it.
- `application.properties` sets the store directory per profile; tests write to
  `target/test-openapi`.
- A contract change is a spec-level change. The frontend consumes generated
  types only.

## Configuration

- Environment-backed, with defaults in `application.properties`:
  `SHORTERURL_RATE_LIMIT_MAX_PER_MINUTE` (5) and
  `SHORTERURL_RATE_LIMIT_MAX_PER_DAY` (10).
- Seed the required values. Never add a source-code constant for a tunable.
- The embedded Basic-auth user in `application.properties` is for local dev
  only. Never reuse it in another environment.

## Tests

- Source under `src/test/java/dev/solocoding/`: `components`, `contract`,
  `controller`, plus `conftest` helpers.
- Naming and AC comments follow the root `AGENTS.md` rule.
- Integration tests need a working container runtime; skip them with
  `./mvnw test` when Podman is unavailable.
