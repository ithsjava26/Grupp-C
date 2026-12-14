## Redis

Redis körs lokalt via Docker Compose.

### Konfiguration

- Version: Redis 7.4
- Host: localhost
- Port: 6379
- Persistent volym: redis-data
- Persistens: AOF (Append Only File)

### Starta Redis

Docker Desktop måste vara igång. Kör följande i projektets rotkatalog:

```bash
docker compose up -d
```

### Verifiera anslutningen

```bash
docker compose exec redis redis-cli ping
```

Förväntat svar: `PONG`.

### Stoppa containrarna

```bash
docker compose down
```

Sparad data bevaras i den persistenta volymen även när containern tas bort.