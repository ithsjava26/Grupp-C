# ADR 0009: Use Primitive Float Arrays for Embeddings

## Status

Accepted

## Context

Embeddings were represented using `List<Double>`, introducing
boxing, object allocation and unnecessary memory overhead
during vector processing.

## Decision

Use primitive `float[]` arrays for embedding representation
throughout the Java application.

Retain double-precision arithmetic for cosine similarity
calculations and BSON doubles for MongoDB storage.

## Consequences

- Reduced in-memory representation overhead.
- Reduced boxing during vector processing.
- Lower numeric precision for stored in-memory vectors.
- Existing MongoDB storage format remains compatible.
- Conversion is required at the persistence boundary.
- No database migration is required.
- Memory and garbage collection improvements have not
  been benchmarked.

See [Evaluation](../evaluation.md) for regression verification.