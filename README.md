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
- Context length: 2048 tokens
- Model parameters: 307.58 million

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

Docker Compose and the Java application read the model configuration
from their respective environments.

When running the application through IntelliJ IDEA, configure
`EMBEDDING_MODEL` under Run/Debug Configurations → Environment variables
if a different model is used.

If no environment variable is specified, the Java application
defaults to `embeddinggemma`.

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

## Embedding Generation

The `EmbeddingService` class handles communication between the Java
application and the local Ollama HTTP API.

The implementation is located in `org.stickman.embedding` and uses
Java's built-in `HttpClient` for HTTP communication and Jackson for
JSON serialization and deserialization.

### Components

| Component | Responsibility |
|---|---|
| `EmbeddingService` | Generates embeddings and handles HTTP communication, validation and errors. |
| `EmbeddingRequest` | Represents the request sent to the Ollama API. |
| `EmbeddingResponse` | Represents the response received from the Ollama API. |

### Usage

```java
EmbeddingService service = new EmbeddingService();

List<Double> embedding = service.generateEmbedding(
        "The cat is sleeping on the sofa.");
```

The `generateEmbedding(String text)` method returns an embedding
vector as a `List<Double>`.

The default EmbeddingGemma model returns 768-dimensional vectors.

### Validation and Error Handling

The service validates:

- Null, empty and whitespace-only input.
- HTTP response status codes.
- JSON response structure.
- Missing, null or empty embedding vectors.
- Vector dimensions for the default model.
- Null and non-finite numeric values.

The service uses a connection timeout of 10 seconds and a request
timeout of 120 seconds to accommodate local model loading and
embedding generation.

| Exception | Cause |
|---|---|
| `IllegalArgumentException` | Invalid text input. |
| `IllegalStateException` | Communication failure, timeout, invalid response, JSON processing failure or interrupted request. |

### Testing

Embedding generation is tested using JUnit 5.

#### Unit Tests

`EmbeddingServiceTest` contains 16 tests covering:

- Input validation.
- HTTP errors.
- Connection failures.
- Request timeouts.
- JSON deserialization.
- Response and vector validation.
- Successful embedding generation from a simulated response.

A temporary HTTP server simulates Ollama responses, allowing the
tests to run independently of Docker and Ollama.

Run the unit tests using:

```bash
mvn test
```

Alternatively, run the `test` lifecycle through the Maven tool
window in IntelliJ IDEA.

#### Integration Tests

`EmbeddingServiceIT` contains five integration tests covering:

- Successful embedding generation.
- Correct vector dimensions.
- Swedish text input.
- Finite numeric values.
- Different embeddings for different texts.

These tests communicate with the actual Ollama API and require
Docker Compose to be running with EmbeddingGemma initialized.

Integration tests are excluded from the default Maven Surefire
test execution and can be run manually through IntelliJ IDEA.

## Text Chunking

Documents are split into smaller, overlapping text chunks before embedding generation.

### Chunking configuration

| Parameter | Value |
|---|---|
| Strategy | Sliding window |
| Chunk size | 250 words |
| Overlap | 30 words (12%) |
| Step size | 220 words |

### Design rationale

- Smaller chunks allow vector search to retrieve more specific and relevant sections of a document.
- Overlapping chunks help preserve semantic context across chunk boundaries.
- Word-based chunking provides a simple, lightweight implementation without requiring an external tokenizer.
- The selected chunk size aims to stay comfortably within EmbeddingGemma's 2048-token context window for typical text.

Word counts are an approximation of token counts and do not guarantee that every chunk fits within the model's context limit.

### Implementation

`ChunkService` provides the following method:

```java
List<String> chunkText(String text)
```

The service returns an ordered list of overlapping text chunks, normalizes whitespace and prevents redundant trailing chunks. Null, empty and blank input is rejected with an `IllegalArgumentException`.

The service is independent of MongoDB, Redis and Ollama.

### Testing

`ChunkServiceTest` contains 12 unit tests covering:

- Input validation
- Chunk sizes and boundaries
- Overlap accuracy
- Word order and content preservation
- Redundant trailing chunk prevention
- Whitespace normalization

All 12 unit tests passed without requiring external services.

## Chunk Embedding Generation

The `ChunkEmbeddingService` combines `ChunkService` and `EmbeddingService` to prepare documents for vector indexing.

### Processing Pipeline

1. Validate document ID, file name and content.
2. Split the document into overlapping text chunks.
3. Generate an embedding for each chunk using Ollama.
4. Construct `Chunk` objects containing source metadata, text and embedding vectors.
5. Return the complete list of embedded chunks.

### Chunk Data Model

Each chunk contains the following fields:

| Field | Type | Description |
|---|---|---|
| `documentId` | `String` | Reference to the source document |
| `fileName` | `String` | Name of the source file |
| `chunkIndex` | `int` | Zero-based position within the document |
| `text` | `String` | Text content of the chunk |
| `embedding` | `List<Double>` | Generated embedding vector |
| `embeddingModel` | `String` | Name of the configured embedding model |

Storing the embedding model allows vector search to identify chunks generated using compatible models.

### Usage

```java
ChunkService chunkService = new ChunkService();
EmbeddingService embeddingService = new EmbeddingService();

ChunkEmbeddingService service =
        new ChunkEmbeddingService(chunkService, embeddingService);

List<Chunk> chunks = service.generateChunkEmbeddings(
        documentId,
        fileName,
        content
);
```

### Error Handling

- Invalid document metadata or content results in an `IllegalArgumentException`.
- Embedding generation failures propagate to the caller.
- No partially generated list is returned if processing fails.

The service is independent of MongoDB and Redis. Database persistence and import failure handling are managed by the calling service.

### Testing

The implementation has been verified through 16 unit tests and 3 integration tests.

Unit tests use simulated embeddings and do not require running Docker containers. Integration tests use Ollama with EmbeddingGemma.

Test coverage includes:

- Input validation
- Single and multiple chunk generation
- Document metadata preservation
- Sequential chunk indexing
- Text and embedding association
- Embedding model metadata
- Exception propagation
- English and Swedish document processing

A live test using a 650-word document produced the following results:

| Chunk index | Word count | Embedding dimensions |
|---|---:|---:|
| 0 | 250 | 768 |
| 1 | 250 | 768 |
| 2 | 210 | 768 |

All tests passed, and the Maven build completed successfully.

## Cosine Similarity

Cosine similarity is used to measure the semantic similarity between embedding vectors by comparing their direction rather than their magnitude.

### Implementation

The `CosineSimilarity` utility class provides a static method for comparing two embedding vectors:

```java
public static double calculate(List<Double> vectorA, List<Double> vectorB)
```

The implementation:

- Calculates the dot product of the two vectors.
- Calculates the magnitude of each vector.
- Divides the dot product by the product of the magnitudes.
- Supports vectors of any matching dimensionality without hardcoding the embedding dimension.

### Similarity Scores

Cosine similarity produces a score between -1 and 1, subject to floating-point rounding:

| Score | Interpretation |
|---|---|
| 1.0 | Identical vector direction |
| Close to 1.0 | High directional similarity |
| 0.0 | Orthogonal vectors |
| Close to -1.0 | Opposing vector directions |
| -1.0 | Completely opposite vector directions |

Higher similarity scores will be used to rank document chunks during vector search.

### Input Validation

The implementation throws an `IllegalArgumentException` when:

- Either vector is null or empty.
- The vectors have different dimensions.
- A vector contains null, NaN or infinite values.
- Either vector has a magnitude of zero.

This prevents invalid calculations and division by zero.

### Usage Example

```java
EmbeddingService embeddingService = new EmbeddingService();

List<Double> query = embeddingService.generateEmbedding(
        "The stickman escaped from prison."
);

List<Double> document = embeddingService.generateEmbedding(
        "The prisoner broke out of jail."
);

double similarity = CosineSimilarity.calculate(query, document);

IO.println("Similarity: " + similarity);
```

Vectors should be generated using the same embedding model to ensure meaningful comparisons.

### Testing and Verification

The implementation has been verified through:

- **18 unit tests** covering mathematical correctness, symmetry, dimensionality and input validation.
- **5 integration tests** using real EmbeddingGemma vectors generated through Ollama.
- Semantic similarity comparisons between related and unrelated English texts.
- Semantic similarity comparisons between related and unrelated Swedish texts.
- Cross-language semantic similarity comparisons between English and Swedish.

All 23 tests passed. Related texts consistently received higher similarity scores than unrelated texts across the tested language scenarios.

Maven clean and test also completed successfully.

### Design Decisions

Cosine similarity was selected because it measures directional similarity independently of vector magnitude, making it suitable for comparing semantic embeddings.

The implementation is independent of MongoDB, Redis and Ollama, allowing mathematical calculations to be tested in isolation and reused within the vector search service.

The calculation has O(n) time complexity for array-backed lists, where n is the number of vector dimensions, and requires O(1) additional space.

## Vector Search

The `VectorSearchService` performs semantic search by comparing
query embeddings with document chunk embeddings using cosine similarity.

Unlike traditional keyword-based search, vector search retrieves
documents based on semantic similarity, allowing relevant results
to be found even when the query and document use different words
or languages.

### Implementation

The vector search process consists of the following steps:

1. Validate the search query before accessing MongoDB.
2. Retrieve stored chunks through `ChunkRepository`.
3. Return an empty result list if no chunks exist.
4. Generate an embedding for the search query.
5. Validate stored chunk embeddings.
6. Calculate cosine similarity between the query and each compatible chunk.
7. Construct search results with source metadata and similarity scores.
8. Sort results by descending similarity score.
9. Return up to five highest-ranking results.

The query embedding is generated only once per non-empty search.

### MongoDB Integration

`VectorSearchService` receives an `EmbeddingService` and a
`ChunkRepository` through constructor injection. The repository
retrieves embedded chunks from the MongoDB `chunks` collection.

The public search entry point accepts only the search query:

```java
List<SearchResult> vectorSearch(String query)
```

Chunks are retrieved for every call, allowing searches to reflect
newly imported, updated or removed chunks without maintaining a
separate in-memory copy between searches.

### Configuration

| Parameter | Value |
|---|---|
| Similarity metric | Cosine similarity |
| Maximum results | 5 |
| Embedding model | EmbeddingGemma (default) |
| Default vector dimensions | 768 |
| Ranking | Descending similarity score |

### Usage

```java
EmbeddingService embeddingService = new EmbeddingService();
ChunkRepository chunkRepository = new ChunkRepository(database);

VectorSearchService vectorSearchService =
        new VectorSearchService(embeddingService, chunkRepository);

List<SearchResult> results =
        vectorSearchService.vectorSearch("Breaking out of jail");
```

The example assumes `database` is an initialized `MongoDatabase`
instance. MongoDB and Ollama must be running, and documents must
be imported and embedded before relevant results can be retrieved.

### Search Results

Both full-text search and vector search use the shared
`SearchResult` record.

Each vector search result contains:

- `documentId` – Identifier of the source document.
- `fileName` – Name of the source file.
- `text` – Content of the matching chunk.
- `score` – Cosine similarity score.
- `chunkIndex` – Position of the chunk within the source document.

Cosine similarity scores range from -1 to 1.
Higher scores indicate greater vector similarity.

Scores represent vector similarity rather than confidence
probabilities or percentages of relevance.

### Embedding Compatibility and Error Handling

To prevent invalid comparisons, the service skips chunks that:

- Are null or missing an embedding.
- Were generated using a different embedding model.
- Are missing embedding model metadata.
- Have incompatible vector dimensions.
- Contain invalid numeric values.
- Have zero-magnitude embedding vectors.

Invalid search queries result in an `IllegalArgumentException`
before database access. Null constructor dependencies are rejected
with a `NullPointerException`.

Storage failures and communication failures during query embedding
generation are propagated to the caller as an `IllegalStateException`
when reported by the repository or embedding service, allowing the
calling layer to handle failures.

An empty chunk collection returns an empty result list without
generating an unnecessary query embedding.

### Semantic Search Evaluation

Before MongoDB integration, a temporary interactive demo was used
to evaluate the standalone vector search pipeline using six embedded documents
covering different subject areas.

The evaluation included synonym recognition, conceptual similarity,
multilingual retrieval and unrelated queries.

| Search query | Top result | Similarity |
|---|---|---:|
| Breaking out of jail | prison.txt | 0.6222 |
| A delicious dessert | cooking.txt | 0.4236 |
| Vilken planet har ringar? | space.txt | 0.5131 |
| How to repair a broken bicycle | prison.txt | 0.3017 |

All three queries with relevant documents retrieved the expected
document in first place.

The results demonstrate:

- Semantic retrieval without exact keyword matches.
- Recognition of synonyms and related concepts.
- Cross-language retrieval between Swedish and English.
- Ranking based on semantic similarity.

The unrelated bicycle query returned lower similarity scores
and a smaller difference between the two highest-ranking results.

No minimum similarity threshold is currently applied.
The service returns the closest available matches, even when
no genuinely relevant document exists.

A larger evaluation dataset would be required to establish
a reliable relevance threshold.

### Performance Observations

Search execution time was measured during the interactive demo
with six embedded chunks stored in memory.

| Search query | Execution time |
|---|---:|
| Breaking out of jail | 40.17 ms |
| A delicious dessert | 24.12 ms |
| Vilken planet har ringar? | 23.53 ms |
| How to repair a broken bicycle | 31.42 ms |
| **Average** | **29.81 ms** |

These measurements include query embedding generation,
HTTP communication with Ollama, cosine similarity calculations
and result ranking.

Additional observations during fault simulation:

| Scenario | Execution time |
|---|---:|
| Search with a corrupted chunk present | 21.98 ms |
| Repeated search | 17.45 ms |
| First search after restarting Ollama | 4642.15 ms |

The increased execution time after restarting Ollama is likely
associated with model loading and initialization.

These observations illustrate the potential performance difference
between cold and warm inference, as well as the potential benefit
of Redis caching for repeated searches.

The measurements are preliminary observations rather than
a controlled scalability benchmark.

MongoDB retrieval and Redis caching were not included
in these measurements.

### Fault Simulation

Before MongoDB integration, manual fault simulations were performed to evaluate robustness
and controlled error handling.

| Scenario | Observed behaviour | Status |
|---|---|---|
| Blank search query | Validation message displayed by the demo | Passed |
| Corrupted embedding | Incompatible chunk excluded from results | Passed |
| Search with corrupted data | Valid rankings and scores remained unchanged | Passed |
| Ollama unavailable | Communication failure detected | Passed |
| Failed search | Error displayed without terminating the demo | Passed |
| Ollama restarted | Search functionality recovered without restarting Java | Passed |

The corrupted embedding was simulated by introducing a chunk
containing a three-dimensional vector instead of the expected
768 dimensions.

The original search was repeated after introducing the corrupted
chunk, producing identical rankings and displayed similarity scores.

### Testing

The vector search implementation is covered by:

- `VectorSearchServiceTest.java` – 31 unit tests.
- `VectorSearchServiceIT.java` – 7 integration tests.

#### Unit Tests

Unit tests use a fake embedding service and a chunk supplier to
provide deterministic vectors and simulate storage independently
of MongoDB and Ollama.

Test coverage includes:

- Input and dependency validation.
- Query embedding generation.
- Similarity ranking and result limits.
- Source metadata preservation.
- Embedding model and vector dimension compatibility.
- Invalid numeric values and zero-magnitude stored vectors.
- Embedding and storage failure propagation.
- Empty storage without unnecessary embedding generation.
- Query validation before storage access.
- Fresh chunk retrieval for every search.

#### Integration Tests

Integration tests use the actual local embedding model and the
complete chunking, embedding, MongoDB persistence and vector search
pipeline.

Test coverage includes:

- Retrieval of relevant documents from stored chunks.
- Semantic and paraphrased queries.
- Swedish and cross-language retrieval.
- Descending similarity ranking.
- Maximum result limits.
- Finite similarity scores within the expected range.

A uniquely named MongoDB test database is created for the test
suite and removed during teardown, leaving application data untouched.

MongoDB and Ollama must be running with the configured embedding
model initialized. Run `VectorSearchServiceIT` manually through
IntelliJ IDEA, as integration tests are excluded from the default
Maven Surefire test execution.

All 38 vector search tests passed after MongoDB integration.
Maven clean and test also completed successfully.

### Design Decisions and Limitations

The current implementation performs an exhaustive comparison
against all compatible chunk embeddings retrieved from MongoDB.

For N chunks with D-dimensional embeddings, the similarity
calculation has a time complexity of O(N × D).
Sorting all valid results adds O(M log M) complexity,
where M is the number of valid results.

This approach was selected for its simplicity, transparency
and suitability for the project's expected dataset size.

Current limitations:

- All stored chunks are loaded into memory and evaluated for each service call.
- Incompatible stored embeddings are silently skipped.
- No minimum relevance threshold is applied.
- Invalid zero-magnitude query embeddings are not handled separately.
- Redis caching and SearchCoordinator integration are pending.

Future improvements could include configurable result limits,
relevance filtering, diagnostic logging and more efficient
vector indexing for larger datasets.

## MongoDB

MongoDB runs locally through Docker Compose as a single-node replica set,
enabling transactions across multiple collections.

### Configuration

- Version: MongoDB 8.0
- Host: localhost
- Host port: 27017
- Container port: 27017
- Persistent volume: mongodb-data
- Replica set: rs0
- Automatic replica set initialization

### Starting MongoDB

Docker Desktop must be running. Execute the following command
from the project's root directory:

```powershell
docker compose up -d
```

The replica set is initialized automatically if required.
No manual initialization is necessary.

### Connection String

```text
mongodb://localhost:27017/?replicaSet=rs0&directConnection=true
```

### Verifying the Connection

```powershell
docker compose ps
```

MongoDB should be marked as healthy.

Verify the replica set status:

```powershell
docker compose exec mongodb mongosh --quiet --eval "rs.status().members[0].stateStr"
```

Expected response: `PRIMARY`.

Or use:

```powershell
docker exec mongodb mongosh --quiet --eval "rs.status().myState"
```
Expected response: `1`.

### Database

```text
nosql_project
```

### Collections

```text
documents
chunks
```

### Transaction Support

The replica set supports atomic transactions across
multiple collections.

Transaction support is verified by MongoTransactionTest,
which covers:

- Successful transaction commit.
- Transaction rollback.
- Changes across multiple collections.
- Isolated test databases with automatic cleanup.

### Updating Existing Containers

After pulling changes to `compose.yaml`, run `docker compose up -d`
from the project root to apply the updated configuration.

If an existing MongoDB container still uses an older configuration,
recreate it without removing its persistent volume:

```powershell
docker compose up -d --force-recreate mongodb
```

Wait until MongoDB is healthy and verify that the replica set reports
`PRIMARY` before running repository or integration tests.

An outdated container without the required replica set configuration
can cause `MongoTimeoutException` errors during repository initialization.
If recreation temporarily fails because port 27017 is occupied, check
for conflicting containers or processes before retrying.

### Stopping the Containers

```powershell
docker compose down
```

Stored data is preserved in the persistent volume even when
the container is removed.

Avoid using `docker compose down -v` if database contents
should be preserved.