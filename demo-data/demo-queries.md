# Stickman demo guide

## 1. Import the demo documents

Import the directory `demo-data/documents` from the CLI. Keep the existing edge-case files in their separate directory. Do not import this guide or the chunk-boundary fixtures as part of the main demo collection.

The nine UTF-8 documents are original, AI-assisted educational demo texts informed by Wikipedia background articles, not copies of those articles. Longer documents contain original illustrations and thought experiments. The source URL is included in each file and listed below. Background article text on Wikipedia is generally provided under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/); these newly written demo texts may likewise be reused under that license.

### Expected initial import (empty demo database)

Word counts include headings and source notes. Expected chunks use 250 words per chunk, 30 shared words and a step of 220. Counts assume the current sliding-window ChunkService and unmodified files.

| File | Language | Words | Expected chunks | Background source |
|---|---|---:|---:|---|
| alcatraz.md | English | 588 | 3 | [Wikipedia: Alcatraz Island](https://en.wikipedia.org/wiki/Alcatraz_Island) |
| artificial-intelligence.md | English | 2709 | 13 | [Wikipedia: Artificial intelligence](https://en.wikipedia.org/wiki/Artificial_intelligence) |
| black-holes.txt | English | 1364 | 7 | [Wikipedia: Black hole](https://en.wikipedia.org/wiki/Black_hole) |
| honungsbin.txt | Swedish | 257 | 2 | [Wikipedia: Honungsbin](https://sv.wikipedia.org/wiki/Honungsbin) |
| machine-learning.txt | English | 432 | 2 | [Wikipedia: Machine learning](https://en.wikipedia.org/wiki/Machine_learning) |
| mars-sv.md | Swedish | 219 | 1 | [Wikipedia: Mars (planet)](https://sv.wikipedia.org/wiki/Mars_(planet)) |
| octopus.md | English | 246 | 1 | [Wikipedia: Octopus](https://en.wikipedia.org/wiki/Octopus) |
| saturn.md | English | 787 | 4 | [Wikipedia: Saturn](https://en.wikipedia.org/wiki/Saturn) |
| vikingatiden.txt | Swedish | 837 | 4 | [Wikipedia: Vikingatiden](https://sv.wikipedia.org/wiki/Vikingatiden) |
| **Total (9 files)** | | **7439** | **37** | |

## 2. Search demo

These are proposed queries and expected relevant documents, not measured search results. Run them before the presentation; choose the clearest examples for the live demo.

### Full-text search

| Query | Expected relevant file(s) |
|---|---|
| Saturn | saturn.md |
| Alcatraz | alcatraz.md |
| vikingatiden | vikingatiden.txt |
| event horizon | black-holes.txt |
| machine learning | machine-learning.txt, artificial-intelligence.md |

Exact behaviour for multi-word queries depends on the full-text search implementation.

### Semantic search

| Query | Expected relevant file(s) |
|---|---|
| Which planet has a spectacular ring system? | saturn.md |
| Astronomical objects from which light cannot escape | black-holes.txt |
| A former jail located on an island | alcatraz.md |
| Clever marine animals with flexible limbs | octopus.md |
| How can a program improve by learning from examples? | machine-learning.txt, artificial-intelligence.md |

### Cross-language search

| Query | Expected relevant file |
|---|---|
| Vilken planet har stora ringar? | saturn.md |
| Ett före detta fängelse på en ö | alcatraz.md |
| Havslevande djur med åtta armar | octopus.md |
| The red planet in our solar system | mars-sv.md |
| Insects that produce honey | honungsbin.txt |
| Scandinavian seafarers and trade in the early Middle Ages | vikingatiden.txt |

### Recommended live demonstration order

1. Import the nine documents; compare the totals with the table.
2. Repeat the import unchanged and show that the files are skipped.
3. Full-text search: `Saturn`.
4. Semantic search: `A former jail located on an island`.
5. Cross-language semantic search: `Vilken planet har stora ringar?`.
6. Repeat that exact query with the same search type to demonstrate a Redis cache hit. Compare statistics before and after.
7. Display search history.
8. Optionally edit a copy of one imported file, import the updated file, and repeat the corresponding query to verify fresh content and cache invalidation. Restore the demo file after the rehearsal.

For a cold-cache demonstration, choose a query not used earlier in the session or wait for the applicable TTL. Do not clear the entire shared Redis database.

### No relevant document

Try `How to repair a dishwasher`. The current vector search ranks the nearest available chunks and does not apply a minimum score. It may return unrelated results instead of an empty list. This is expected, not a failed search.

## 3. Edge cases (existing files)

Import separately from the main documents.

- Empty file and whitespace-only file: rejected.
- Unsupported CSV: rejected when explicitly imported, or skipped during directory import according to the import contract.
- Short valid text: imported with one chunk.

## 4. Optional exact chunk boundaries

These synthetic files are intentionally not natural prose. Import them separately, or test directly with ChunkService. Each contains numbered tokens, so checking for overlap is straightforward.

| File | Words | Expected chunk lengths |
|---|---:|---|
| words-250.txt | 250 | 250 |
| words-251.txt | 251 | 250, 31 |
| words-470.txt | 470 | 250, 250 |
| words-471.txt | 471 | 250, 250, 31 |

The last 30 words of a non-final chunk should also appear at the beginning of the next. The 250- and 470-word cases should not produce redundant trailing chunks. These files are not used in semantic relevance testing.

## 5. Optional update and failure checks

- Modify a temporary copy of a document, reimport it using the same path, and verify that stale chunks disappear only after a successful update.
- In an isolated test environment, stop Ollama, attempt an import or a non-cached search, and confirm the failure is visible. Restart Ollama and wait for it to be ready before retrying.
- Confirm a failed import does not leave a partially stored document, a failed update preserves the previous version, and a failed search is not cached.

Run these checks once the relevant team integrations are complete. Keep live demo steps short and rehearse before presenting.
