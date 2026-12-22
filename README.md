# Stickman

```text
    .-""""-.
   /  o  o  \
  |    ^     |
  |  \___/   |
   \________/
     /| |\
    / | | \
      / \
     /   \
```

A locally hosted document search engine combining full-text
search, semantic vector search and Redis caching.

Developed as a group project at IT-Högskolan.

## Features

- TXT and Markdown file and directory import.
- Duplicate detection and document updates.
- Full-text and semantic vector search.
- Multilingual retrieval in Swedish and English.
- Similarity threshold filtering.
- Redis caching with TTL and automatic invalidation.
- Search statistics and reusable search history.
- Atomic document and chunk storage.
- Interactive CLI with execution times and error handling.

## Technology Stack

Java 27 · Maven · MongoDB · Redis · Ollama · EmbeddingGemma
· Docker Compose · JUnit 5 · Mockito

## Getting Started

### Prerequisites

- JDK 27
- Maven
- Docker Desktop

### Start the Services

Clone the repository, start Docker Desktop and run
the following command from the project root:

```bash
docker compose up -d
```

Verify service status and model availability:

```bash
docker compose ps -a
docker compose exec ollama ollama list
```

Wait until MongoDB and Ollama are healthy, Redis is running
and `ollama-init` has exited successfully.

### Run the Application

1. Open the project in IntelliJ IDEA.
2. Select JDK 27 as the project SDK.
3. Load the Maven dependencies.
4. Run `src/main/java/org/stickman/Main.java`.

### Main Menu

| Option | Action |
|---|---|
| 1 | Import file |
| 2 | Import directory |
| 3 | Full-text search |
| 4 | Vector search |
| 5 | Search history |
| 6 | Statistics |
| 0 | Exit |

### Try the Demo

Select option `2` and import:

```text
demo-data/documents
```

Try the following searches:

| Search Type | Query |
|---|---|
| Full-text | Saturn |
| Full-text | machine learning |
| Vector | A former jail located on an island |
| Vector | Vilken planet har stora ringar? |
| Vector | Insects that produce honey |

Repeat the same search within five minutes to demonstrate
Redis caching.

See [Demo Queries](demo-data/demo-queries.md) for more examples.

### Stop the Services

Exit the application using option `0`, then run:

```bash
docker compose down
```

Persistent data is preserved. Avoid using `docker compose down -v`
unless a complete environment reset is intended.

## Testing

Run unit tests:

```bash
mvn clean test
```

Start the required services before running the complete
test suite:

```bash
docker compose up -d
mvn clean verify
```

See [Testing and Verification](docs/testing.md) for test
coverage, prerequisites and verification results.

## Documentation

- [Technical Architecture](docs/architecture.md)
- [Architecture Decision Records](docs/adr/)
- [Testing and Verification](docs/testing.md)
- [Evaluation](docs/evaluation.md)
- [Configuration and Troubleshooting](docs/configuration.md)

## Contributors

- Nanga – MongoDB, document import and full-text search.
- Laura – Embedding generation, chunking and vector search.
- Per – Redis, caching and CLI integration.