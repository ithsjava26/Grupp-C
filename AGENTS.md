# AGENTS.md

## Project

Stickman is a Java CLI application combining MongoDB
full-text search, semantic vector search and Redis caching.

## Development Environment

- JDK 27
- Maven
- Docker Compose
- JUnit 5
- IntelliJ IDEA

Start required services before running database-dependent tests:

```bash
docker compose up -d