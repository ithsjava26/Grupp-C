# AGENTS.md

## Project

Stickman is a Java CLI application combining MongoDB
full-text search, semantic vector search and Redis caching.

## Development Environment

- JDK 27
- Maven
- Docker Compose
- JUnit 5 and Mockito
- IntelliJ IDEA

Run unit tests using Maven Surefire:

```bash
mvn clean test
```

Start the required services before running the complete
test suite:

```bash
docker compose up -d
```

Wait until the services are ready and `ollama-init`
has exited successfully, then run:

```bash
mvn clean verify
```

Maven Failsafe executes integration tests during
the integration-test and verify phases.

## Coding Conventions

- Use English for code, comments and documentation.
- Use `IO.println` and `IO.readln` for CLI interaction.
- Follow existing package structure and naming conventions.
- Prefer constructor-based dependency injection.
- Keep responsibilities separated between components.
- Avoid unnecessary dependencies and unrelated refactoring.
- Add or update tests when changing application behaviour.

## Architectural Constraints

- MongoDB is the source of truth.
- Document and chunk writes must remain atomic.
- Embeddings use primitive `float[]` arrays in Java.
- Cosine similarity uses double-precision arithmetic.
- MongoDB embeddings are persisted as BSON doubles.
- Preserve embedding model and dimension compatibility.
- Failed searches must not be cached.
- Document changes must invalidate outdated search results.

## Testing

- Name unit test classes `*Test.java`.
- Name integration test classes `*IT.java`.
- Keep unit tests independent of external services.
- Use Mockito to isolate dependencies where appropriate.
- Use isolated databases and Redis keys for integration tests.
- Remove temporary test data after execution.
- Never delete application data during testing.
- Report test failures rather than bypassing assertions.

## Documentation

Keep documentation concise and implementation-oriented.

- README: project overview and startup instructions.
- Architecture: components and implementation.
- Configuration: settings and troubleshooting.
- Evaluation: experiments, results and limitations.
- Testing: coverage and verification.
- ADRs: architectural decisions and consequences.

Avoid duplicating information across documents.
Record new architectural decisions in separate ADRs
rather than rewriting accepted decisions.

## Git Workflow

- Keep `main` stable.
- Use focused branches and descriptive commits.
- Avoid unrelated changes.
- Do not commit credentials, generated files or local
  environment settings.
- Do not commit, push or merge without explicit approval.

## References

- [Architecture](docs/architecture.md)
- [Configuration](docs/configuration.md)
- [Testing](docs/testing.md)
- [Evaluation](docs/evaluation.md)
- [Architecture Decisions](docs/adr/)