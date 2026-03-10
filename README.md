# Company Search Service

Production-ready microservice for unified company verification and search. Designed as a high-performance bridge between multiple 3rd-party providers with a heavy focus on resilience, data consistency, and cost-optimization.
## Tech Stack
* **Java 21** & **Spring Boot 3.4**
* **PostgreSQL** & **Flyway** (Migrations)
* **Redis** (Idempotency & Query Caching)
* **Redisson** (Distributed Locking)
* **Resilience4j** (Circuit Breakers, Retries & Fallbacks)
* **Testcontainers** (Integration Tests)
* **MapStruct** & **Lombok**
* **Google Java Format** (Strict code style)

## Key Features
* **Dual-Layer Caching:** 
  * **Idempotency Cache:** Prevents duplicate processing of the same `verificationId`.
  * **Query Cache:** Global cache for company results based on the search query, significantly reducing 3rd-party API costs.
* **Distributed Locking (Redisson):** Prevents "Cache Stampede" and ensures that concurrent requests for the same verification are processed exactly once.
* **Resilient Fallback Flow:** Automatic failover from **FREE** to **PREMIUM** providers using `Resilience4j` Circuit Breakers and Retries.
* **Asynchronous Audit:** Verification results are persisted to the database asynchronously via Spring Event Listeners to minimize API latency.
* **High Availability:** Built-in fallbacks to return cached or database data even when Redis or 3rd-party providers are temporarily unavailable.
* **Code Quality:** Strict quality gates with `JaCoCo` (75%+ coverage) and automated code formatting.

---

## API Endpoints

| Method | Endpoint                             | Description | Cache Type |
| :--- |:-------------------------------------| :--- | :--- |
| **GET** | `/api/verifications/backend-service` | Process company search/verification | Idempotency & Query |
| **GET** | `/api/verifications/{uuid}`          | Fetch stored verification from DB | None |
---

## Getting Started

### Prerequisites
* Docker & Docker Compose
* Maven 3.9+

### Run Everything (Docker)
This is the easiest way to start. It spins up the App, Postgres, and Redis (with a pre-configured realm and users).
```bash
docker-compose up --build
```

### Local Development
If you want to run the application from your IDE:

### Start infrastructure:

```bash
docker-compose up -d postgres redis
```
Run app with local profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```
Note: The build will fail if code is not properly formatted. To fix formatting, run:

```bash
mvn git-code-format:format-code
```

### Technical Implementation Details
Caching Strategy & Double-Checked Locking
The service implements a sophisticated caching mechanism within processVerification. It first checks for idempotency, then queries the global cache. Upon a cache miss, it acquires a distributed lock via Redisson and performs a "double-check" to ensure no other thread has populated the cache in the meantime.

Resilience & Fallbacks
We use a tiered provider approach managed by CompanySearchProvider:

Free Provider: First attempt for every new search.

Premium Provider: Automatic fallback if the Free provider returns no results or is unavailable (Circuit Breaker).

Database/Cache Fallback: Last resort if all external services are down, ensuring maximum uptime.

### Testing
The project maintains high testing standards:

Unit Tests: Focus on business logic and full coverage of Resilience4j fallback methods.

Integration Tests: Use Testcontainers to ensure the code works against real PostgreSQL and Redis instances.

``` bash
mvn clean verify
```

### Documentation & Tools
Swagger UI: http://localhost:8080/api/swagger-ui/index.html

### Postman:
Collections are available in the `/postman` directory.

### Database Migrations:
Managed by `Flyway` (scripts in src/main/resources/db/migration).
