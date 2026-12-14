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

A locally hosted document search engine combining full-text search,
semantic vector search and Redis caching.

## Redis

Redis runs locally through Docker Compose.

### Configuration

- Version: Redis 7.4
- Host: localhost
- Host port: 6380
- Container port: 6379
- Persistent volume: redis-data
- Persistence: AOF (Append Only File)

### Starting Redis

Docker Desktop must be running. Execute the following command
from the project's root directory:

```bash
docker compose up -d
```

### Verifying the Connection

```bash
docker compose exec redis redis-cli ping
```

Expected response: `PONG`.

### Stopping the Containers

```bash
docker compose down
```

Stored data is preserved in the persistent volume even when
the container is removed.


## Ollama and EmbeddingGemma

Ollama runs locally through Docker Compose and is used to generate
embedding vectors for the project's semantic search functionality.

### Configuration

- Ollama version: 0.40.22
- Default model: EmbeddingGemma
- Host: localhost
- Port: 11434
- API endpoint: `/api/embed`
- Model size: 621 MB
- Vector dimensions: 768
- Language support: Multilingual
- Persistent volume: ollama-data
- Model configuration variable: `EMBEDDING_MODEL`

### Starting Ollama

Docker Desktop must be running. Execute the following command
from the project's root directory:

```bash
docker compose up -d
```

The embedding model is automatically downloaded by the `ollama-init`
initialization service once the Ollama server is healthy.

No manual installation of Ollama or EmbeddingGemma is required.
An internet connection is required for the initial model download.

### Verifying Model Installation

Check the initialization logs:

```bash
docker compose logs ollama-init
```

Expected result: `success`.

Verify that the model is installed:

```bash
docker compose exec ollama ollama list
```

Expected result: `embeddinggemma:latest`.

The initialization service automatically stops after completing
the installation. An exit code of 0 indicates successful initialization.

Wait for the initialization service to complete before running
the Java application.

### Changing the Embedding Model

EmbeddingGemma is used as the default model unless another model
is specified through the `EMBEDDING_MODEL` environment variable.

Example using PowerShell:

```powershell
$env:EMBEDDING_MODEL = "bge-m3"
docker compose up -d
```

To restore the default model:

```powershell
Remove-Item Env:EMBEDDING_MODEL
docker compose up -d
```

**Important:** The Java application must use the same embedding model
as the model configured in Docker Compose.

When switching embedding models, existing embedding vectors must
be regenerated. Different models may have different vector dimensions
and represent semantic information differently.

### Stopping the Containers

```bash
docker compose down
```

Downloaded models are preserved in the persistent `ollama-data`
volume even when the containers are removed.

Avoid using `docker compose down -v` if downloaded models
and database contents should be preserved.

### Embedding Model Selection

EmbeddingGemma was selected based on its relatively low resource
requirements, multilingual support and ability to generate
768-dimensional embedding vectors.

The model can run locally without a dedicated GPU or reliance
on external AI services.

### Model Verification

Before integration with Docker Compose, a Proof of Concept (PoC)
was conducted in a separate Docker container.

The following functionality was verified:

- Local model execution.
- HTTP API communication.
- Generation of 768-dimensional embedding vectors.
- Batch embedding generation within a single API request.
- Semantic similarity between Swedish and English texts.

After integration with Docker Compose, the following functionality
was also verified:

- Configurable model selection through an environment variable.
- Automatic model initialization at startup.
- Ollama server healthcheck.
- HTTP API communication.
- Persistent volume storage.
- Model availability after container recreation.

### Test Results

Semantic similarity was evaluated using cosine similarity to
investigate the model's ability to identify related content
within and across different languages.

| Comparison | Cosine similarity |
|---|---:|
| Identical sentences | 1.0000 |
| Related sentences in Swedish | 0.8252 |
| Related sentences in Swedish and English | 0.8146 |
| Related sentences in English | 0.7868 |
| Unrelated sentences in Swedish | 0.3420 |
| Unrelated sentences in Swedish and English | 0.2713 |
| Unrelated sentences in English | 0.2542 |

The initial test results demonstrate a clear distinction between
semantically related and unrelated content, including comparisons
across language boundaries.

Although conducted on a limited dataset, these results support
the selection of EmbeddingGemma for the project's semantic search
functionality, where both documents and search queries may be
written in Swedish or English.

## MongoDB

MongoDB runs locally through Docker Compose.

### Configuration

- Version: Mongo 8.0
- Host: localhost
- Host port: 27017
- Container port: 27017
- Persistent Volume: mongodb-data
- Persistence: AOF (Append Only File)

### Starting MongoDB

Docker Desktop must be running. Execute the following command
from the project's root directory:

```bash

docker compose up -d
```

### MongoDB

Connection string:

```text
mongodb://localhost:27017
```

### Verifying the Connection

```bash
docker exec -it mongodb mongosh
```
If result prompt is - > test>, Then it's successfully connected! 


Database:

```text
nosql_project
```

Collections:

```text
documents
chunks
```
### Stopping the Containers

```bash
docker compose down
```
Stored data is preserved in the persistent volume even when
the container is removed.