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


## Ollama och EmbeddingGemma

Ollama används för lokal generering av embeddings med modellen EmbeddingGemma.

### Konfiguration

- Ollama-version: 0.40.22 (testad version)
- Modell: EmbeddingGemma
- Host: localhost
- Port: 11434
- API-endpoint: `/api/embed`
- Modellstorlek: 621 MB
- Vektordimensioner: 768
- Språkstöd: flerspråkigt

### Val av embedding-modell

EmbeddingGemma valdes utifrån dess relativt låga resurskrav,
flerspråkiga stöd och förmåga att generera 768-dimensionella
embedding-vektorer. Modellen kan köras lokalt utan ett dedikerat
grafikkort eller beroende av externa AI-tjänster.

### Verifiering av modellen

Innan integration med Docker Compose genomfördes en Proof of Concept
(PoC) i en separat Docker-container.

Följande funktionalitet verifierades:

- Lokal exekvering av modellen.
- Kommunikation via HTTP API.
- Generering av 768-dimensionella embedding-vektorer.
- Generering av flera embeddings i samma API-anrop.
- Semantisk likhet mellan svenska och engelska texter.

### Testresultat

Semantisk likhet testades med cosine similarity för att undersöka
modellens förmåga att identifiera relaterat innehåll inom och
mellan olika språk.

| Jämförelse | Cosine similarity |
|---|---:|
| Identiska meningar | 1,0000 |
| Relaterade meningar på svenska | 0,8252 |
| Relaterade meningar på svenska och engelska | 0,8146 |
| Relaterade meningar på engelska | 0,7868 |
| Orelaterade meningar på svenska | 0,3420 |
| Orelaterade meningar på svenska och engelska | 0,2713 |
| Orelaterade meningar på engelska | 0,2542 |

De inledande testresultaten visar en tydlig skillnad mellan
semantiskt relaterat och orelaterat innehåll, även vid jämförelser
över språkgränserna.

Resultaten stödjer valet av EmbeddingGemma för projektets
semantiska sökfunktion, där både dokument och sökfrågor kan
förekomma på svenska och engelska.