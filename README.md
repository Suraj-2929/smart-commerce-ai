# SmartCommerce AI — Event-Driven E-Commerce Microservices Platform

An end-to-end, event-driven e-commerce microservices architecture built with **Java 17**, **Spring Boot 4.2**, **Spring Cloud**, **Spring Security (JWT)**, **Spring AI**, **PostgreSQL (`pgvector`)**, **Apache Kafka**, and **Redis**, complete with an interactive **StoreFront & AI Support Chat UI**.

---

## System Architecture

All external browser and API traffic enters through the **API Gateway (`9090`)**, which handles stateless JWT verification, Redis rate limiting, and dynamic load-balanced routing via **Netflix Eureka (`8761`)**.

### Microservices & Infrastructure

| Component | Port | Responsibility & Stack |
| :--- | :--- | :--- |
| **`discovery-server`** | `8761` | Netflix Eureka service registry for dynamic service discovery |
| **`api-gateway`** | `9090` | Spring Cloud Reactive Gateway, JWT edge authentication, Redis token-bucket rate limiting, and static StoreFront UI |
| **`product-service`** | `8081` | Product catalog CRUD (Spring Data JPA) + natural-language semantic search (`pgvector` cosine similarity) |
| **`order-service`** | `8082` | Checkout processing, synchronous OpenFeign stock deduction, Resilience4j Circuit Breaker, and Kafka producer |
| **`ai-support-service`** | `8083` | Agentic AI assistant using Spring AI `@Tool` calling + asynchronous Kafka consumer (`order-events`) |
| **PostgreSQL (`pgvector`)** | `5433` | Relational persistence (`products`, `orders`) + vector embeddings (`vector_store`) |
| **Apache Kafka** | `9092` | KRaft-mode event broker streaming `OrderPlacedEvent` messages on topic `order-events` |
| **Redis** | `6379` | Distributed token-bucket backing store for API Gateway `RequestRateLimiter` |

---

## Key Engineering Highlights

* **Edge JWT Security & RBAC (`api-gateway`):** Stateless `HS256` JWT generation and validation via a reactive `WebFilter`, `BCrypt` password hashing, and verified `X-Auth-User` / `X-Auth-Role` header propagation to downstream services.
* **AI Semantic Vector Search (`product-service`):** Embeds product descriptions into PostgreSQL `pgvector` using Gemini embeddings so shoppers can search by intent (e.g., *"something to keep me dry on a motorbike"*).
* **Fault-Tolerant Inter-Service Calls (`order-service`):** Uses OpenFeign for synchronous stock checks/deductions wrapped in a **Resilience4j Circuit Breaker** (`CLOSED` / `OPEN` / `HALF-OPEN`) with automatic `PENDING_VERIFICATION` fallback persistence.
* **Event-Driven & Agentic AI (`ai-support-service`):**
  * **Synchronous Agent:** Exposes `@Tool` methods (`getOrderByNumber`, `searchProductCatalog`) to Gemini so the assistant queries live database state rather than hallucinating, backed by direct tool-execution fallback if the LLM API spikes.
  * **Asynchronous Consumer:** Listens to Kafka topic `order-events` (`groupId = ai-support-group`) to generate post-purchase confirmation and product care notes without blocking checkout latency.
* **Single-Page Web StoreFront & AI Console:** Served directly from `http://localhost:9090` with JWT login/registration, semantic search chips, 1-click checkout, live order tracking, Kafka alert feed, and AI chat sidebar.

---

## Project Structure

```text
smart-commerce-ai/
├── docker-compose.yml          # PostgreSQL (pgvector), Kafka (KRaft), Redis
├── discovery-server/           # Netflix Eureka Server (:8761)
├── api-gateway/                # Reactive Gateway, JWT Security & StoreFront UI (:9090)
├── product-service/            # Catalog JPA + pgvector Semantic Search (:8081)
├── order-service/              # Orders, OpenFeign, Resilience4j & Kafka Producer (:8082)
└── ai-support-service/         # Spring AI @Tool Agent & Kafka Consumer (:8083)