# 0001 - Use Docker Compose

## Status

Accepted

## Context

The application requires MongoDB, Redis and Ollama.
Each team member needs a consistent local development environment.

## Decision

Use Docker Compose to configure and manage external services,
persistent volumes, healthchecks and model initialization.

## Consequences

- Consistent development environment across the team.
- Simplified setup and service management.
- No separate manual installation of external services.
- Requires Docker and sufficient local system resources.