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
- Redis caching with TTL, search statistics and history.
- Atomic document and chunk storage.

## Technology Stack

Java 27 · Maven · MongoDB · Redis · Ollama · EmbeddingGemma
· Docker Compose · JUnit 5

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

MongoDB, Redis and Ollama are configured automatically.
EmbeddingGemma is downloaded during initial startup.

Verify that the services and embedding model are ready:

```bash
docker compose ps -a
docker compose exec ollama ollama list
```

Wait until `ollama-init` has exited successfully
before running the application.

### Run the Application

CLI execution instructions will be added after final integration.

### Stop the Services

```bash
docker compose down
```

Persistent data is preserved between container restarts.
Avoid using `docker compose down -v` unless you intend
to remove stored data.

## Configuration

| Service | Host | Port |
|---|---|---:|
| MongoDB | localhost | 27017 |
| Redis | localhost | 6380 |
| Ollama | localhost | 11434 |

MongoDB connection string:

```text
mongodb://localhost:27017/?replicaSet=rs0&directConnection=true
```

Default embedding model: `embeddinggemma`

## Testing

```bash
mvn clean test
```

See [Testing and Verification](docs/testing.md) for
integration tests and test coverage.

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

## Project Status

Final integration and end-to-end verification are ongoing.