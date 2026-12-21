# Configuration and Troubleshooting

## Service Configuration

| Service | Version | Host Port | Container Port | Volume |
|---|---|---:|---:|---|
| MongoDB | 8.0 | 27017 | 27017 | mongodb-data |
| Redis | 7.4 | 6380 | 6379 | redis-data |
| Ollama | 0.40.22 | 11434 | 11434 | ollama-data |

All services are managed through Docker Compose
and exposed locally.

MongoDB uses a single-node replica set (`rs0`).
Redis uses AOF persistence.

## Service Verification

Check container status:

```bash
docker compose ps -a
```

### MongoDB

```bash
docker compose exec mongodb mongosh --quiet --eval "rs.status().members[0].stateStr"
```

Expected response: `PRIMARY`.

### Redis

```bash
docker compose exec redis redis-cli ping
```

Expected response: `PONG`.

### Ollama

```bash
docker compose logs ollama-init
docker compose exec ollama ollama list
```

Expected model: `embeddinggemma:latest`.

The initialization service should exit with code 0.

## Changing the Embedding Model

The default embedding model is `embeddinggemma`.

To select another model using PowerShell:

```powershell
$env:EMBEDDING_MODEL = "bge-m3"
docker compose up -d
```

To restore the default:

```powershell
Remove-Item Env:EMBEDDING_MODEL
docker compose up -d
```

Docker Compose and the Java application must use
the same model configuration.

When running through IntelliJ IDEA, configure
`EMBEDDING_MODEL` under Run/Debug Configurations
if using a different model.

Changing models requires regenerating existing embeddings
and invalidating outdated cached search results.

## Persistent Storage

Stopping the services preserves database contents
and downloaded models:

```bash
docker compose down
```

To remove containers and their associated volumes:

```bash
docker compose down -v
```

**Warning:** Removing volumes deletes stored database
contents, cached data and downloaded models.

## Troubleshooting

| Issue | Recommended Action |
|---|---|
| MongoDB connection timeout | Verify container health and replica set status. |
| Redis connection refused | Verify that Redis is running and host port 6380 is used. |
| Embedding model unavailable | Check initialization logs and installed models. |
| Port already occupied | Check for conflicting containers or processes. |
| Incompatible embeddings | Verify model configuration and regenerate outdated embeddings. |

### Outdated MongoDB Container

If MongoDB still uses an older configuration, recreate
the container without removing its persistent volume:

```bash
docker compose up -d --force-recreate mongodb
```

Wait until MongoDB is healthy and reports `PRIMARY`
before running the application or database tests.