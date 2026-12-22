# 0007 - Use MongoDB Replica Set

## Status

Accepted

## Context

Documents and their embedded chunks are stored in separate
MongoDB collections and must remain consistent during updates.

## Decision

Configure MongoDB as a single-node replica set to enable
atomic transactions across collections.

## Consequences

- Document and chunk changes can be committed atomically.
- Document and chunk operations participate in the same MongoDB transaction through a shared `ClientSession`, preventing partially committed imports and updates.
- Failed transactions can be rolled back.
- Replica set initialization is required.
- A single-node replica set does not provide high availability.