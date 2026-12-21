# MarketLens

AI-powered stock insight app. Enter a company name, and MarketLens fetches
the latest news, retrieves related context from a vector database, and uses
Gemini to summarize sentiment, positives and risks.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-Xmx350m", "-XX:+UseSerialGC", "-jar", "app.jar"]
> Educational project only. Not financial advice.

## Features
- Fetches latest news for a company or stock
- Cleans and de-duplicates headlines before sending them to the LLM
- RAG: stores embeddings in PostgreSQL (pgvector) and retrieves relevant context
- Gemini-generated summary: sentiment, key positives, key risks
- Simple web UI served by Spring Boot

## Tech Stack
| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4 |
| AI | Spring AI, Google Gemini (chat + `gemini-embedding-001`) |
| Database | PostgreSQL + pgvector |
| Frontend | HTML, CSS, JavaScript |
| Build | Maven |

## How it works
```
User enters company
   → NewsService (fetch + clean headlines)
   → VectorStore (pgvector similarity search)
   → Gemini (analysis from provided data only)
   → JSON response → UI
```

## Run locally

**Prerequisites:** JDK 21, Maven, Docker

1. Clone the repo
   ```bash
   git clone <your-repo-url>
   cd MarketLens
   ```
2. Start PostgreSQL with pgvector
   ```bash
   docker run -d --name pgvector -p 5455:5432 \
     -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=marketlens \
     pgvector/pgvector:pg16
   ```
3. Set environment variables (see below)
4. Run
   ```bash
   ./mvnw spring-boot:run
   ```
5. Open `http://localhost:8085`

## Environment variables
| Name | Purpose |
|---|---|
| `<GEMINI_API_KEY>` | Gemini API key |
| `<DB_URL>` | JDBC URL of the Postgres database |
| `<DB_USERNAME>` | Database user |
| `<DB_PASSWORD>` | Database password |

Use the exact names from your `application.properties`.

## Limitations
- Analysis uses news headlines only, not full articles
- News comes from Google News RSS, which is intended for personal, non-commercial use
- LLM output can be wrong; always verify before acting on it

## Future improvements
- Add historical price data and Java-calculated stats
- Caching and rate limiting
- Use an official news API
- Automated tests and CI