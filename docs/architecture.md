# Architecture

This document describes the runtime architecture, major components, and request/event flows of the system. It reflects the current codebase: API Gateway + two BFFs (Aggregator and Orchestrator), two domain services (Order, Inventory), service discovery (Eureka), Kafka for asynchronous saga orchestration, and Postgres via R2DBC.

Tip: To render the diagram below in VS Code, install a Mermaid preview extension (e.g., "Markdown Preview Mermaid Support").

```mermaid
flowchart LR
  subgraph Cluster[Kubernetes Cluster]
    direction TB
    AGW["API Gateway\n(spring-cloud-gateway)\nPublic Ingress"]
    Eureka["Service Discovery (Eureka)"]
    subgraph BFFs[BFF Layer]
      direction LR
      BFFA["BFF Aggregator\n(read)"]
      BFFO["BFF Orchestrator\n(write/saga)"]
    end
    subgraph Services[Domain Services]
      direction LR
      Order["Order Service\n(Cluster-internal)\nReplica: 2"]
      Inventory["Inventory Service\n(Cluster-internal)\nReplica: 2"]
    end
    AGW -->|GET| BFFA
    AGW -->|POST/PUT/PATCH/DELETE| BFFO
    BFFA -->|REST| Order
    BFFA -->|REST| Inventory
    BFFO -->|REST / Kafka| Order
    BFFO -->|REST / Kafka| Inventory
    Order -.->|register| Eureka
    Inventory -.->|register| Eureka
  end

  subgraph Infra[External Services (Docker Desktop)]
    direction LR
    Prom["Prometheus\n(scrapes /actuator/prometheus)"]
    Graf["Grafana (dashboards)"]
    OTel["OpenTelemetry Collector\n(receives traces)"]
    Jaeger["Jaeger / Tracing UI"]
    Kafka["Kafka (external)\nlocalhost:9092"]
    PG["Postgres (external)\nlocalhost:5433"]
    CM["ConfigMap\n(inventory.lowStockThreshold)"]
    Redis["Redis (external)\nlocalhost:6379"]
  end

  Prom --> Graf
  Order -->|metrics & traces| Prom
  Inventory -->|metrics & traces| Prom
  AGW -->|metrics & traces| Prom
  BFFA -->|metrics| Prom
  BFFO -->|metrics| Prom
  Order -->|otel-traces| OTel
  Inventory -->|otel-traces| OTel
  OTel --> Jaeger
  Kafka --> Order
  Kafka --> Inventory
  Order -->|reads/writes| PG
  Inventory -->|reads/writes| PG
  CM -.->|mounted at /config| Inventory
  AGW -->|token bucket| Redis

  click BFFA href "../bff-aggregator/" "Open bff-aggregator module"
  click BFFO href "../bff-orchestrator/" "Open bff-orchestrator module"
  click Order href "../order-service/" "Open order-service module"
  click Inventory href "../inventory-service/" "Open inventory-service module"
  click AGW href "../api-gateway/" "Open api-gateway module"
```

## Components

- API Gateway
  - Spring Cloud Gateway. Provides the only public entry point, routing GET requests to the BFF Aggregator and write operations (POST/PUT/PATCH/DELETE) to the BFF Orchestrator. Applies Redis-backed rate limiting per client IP and proxies Swagger UI/Docs for both BFFs. Integrates with Eureka for discovery and load balancing.

- BFF Aggregator (reads)
  - Optimizes read APIs for the client. Aggregates/composes data from Order and Inventory through synchronous HTTP calls.

- BFF Orchestrator (writes/sagas)
  - Handles state-changing operations and orchestrates cross-service flows. Supports asynchronous saga execution using Kafka topics defined under the `saga.topics.*` namespace.

- Order & Inventory services
  - Domain microservices using Spring Boot. Persistence via R2DBC Postgres (schemas `orderdb` and `inventorydb`). Each service owns its data and participates in sagas using the Outbox pattern: domain changes persist an outbox record; background publishers flush outbox events to Kafka.

- Kafka
  - Event bus for saga choreography and status updates. Topics configured in application YAML (e.g., `order.created`, `inventory.reservation.completed`, `saga.completed`, `inventory.deduct`).

- Redis
  - Backing store for the gateway's token-bucket rate limiter. Provided locally via Docker Compose; in other environments point `SPRING_DATA_REDIS_*` (host/port) and `GATEWAY_RATE_LIMIT_*` (replenish, burst, tokens) to your Redis deployment.

- Eureka
  - Service registry for discovery-based routing and client-side load balancing.

- Observability
  - Micrometer + Actuator Prometheus endpoint on each service. Optional OpenTelemetry exporter/agent to push traces to an OTel Collector and view in Jaeger.

## Public ingress and endpoints

- API Gateway is the sole public ingress. All external HTTP traffic, including Swagger UI and OpenAPI docs, must go through the gateway.
- Business APIs exposed via gateway only:
  - Orders: `/api/orders/**` — GET routed to Aggregator; POST/PUT/PATCH/DELETE routed to Orchestrator
  - Inventory: `/api/inventory/**` — GET routed to Aggregator; POST/PUT/PATCH/DELETE routed to Orchestrator
- Swagger (via gateway only):
  - Aggregator UI/docs: `/aggregator/swagger-ui.html`, `/aggregator/v3/api-docs`
  - Orchestrator UI/docs: `/orchestrator/swagger-ui.html`, `/orchestrator/v3/api-docs`
- Individual service ports are cluster-internal (Compose/K8s). Do not expose Order/Inventory/BFF services directly; publish only the gateway Service.

## Data and control flows

1) Read (query) path
   - Client → Gateway → BFF Aggregator → (Order, Inventory) → Aggregated response. Low latency; scales independently from write path.

2) Write (command) path
   - Client → Gateway → BFF Orchestrator → Order/Inventory.
   - Orchestrator can run synchronously for simple flows, or start an async saga: return 202 Accepted and allow the client to poll or subscribe to updates.

3) Saga/Outbox pattern
  - Services record domain mutations and an outbox entry in a single local transaction. A background publisher reads the outbox and publishes to Kafka. Other services consume and produce subsequent events (e.g., reservation completed) until the saga completes.
  - Saga-related configuration is defined under `saga.*` in each service's `application.yml` and injected via configuration properties or `@Value` placeholders (e.g., `saga.topics.*`).

## Environments & deployment

- Local (docker-compose)
  - Starts Eureka, Postgres, Kafka/Zookeeper, Redis, and all application services. Services use R2DBC Postgres by default; environment variables in `docker-compose.yml` provide connection details.

- Kubernetes (k8s/)
  - Only application services (gateway, BFFs, domain services) and Eureka run in the cluster.
  - Kafka/ZooKeeper, Postgres, and Redis run on Docker Desktop and are accessed from the cluster via `kubernetes.docker.internal`.
  - Update image references, apply `k8s/`, and ensure Docker Desktop containers are up on the host.

## Notes

- Data ownership: Each microservice owns its schema. Cross-service consistency is achieved via saga rather than distributed transactions.
- Resilience: Prefer async interactions through Kafka at scale; reserve synchronous calls for read composition or simple commands.
- Config: Kafka bootstrap servers, R2DBC URLs, and saga topics are configurable via environment variables and YAML (`application.yml`).

If you want a PNG/SVG export or to add a service mesh (mTLS), externalized secrets, or CI/CD details, say which elements to include and I’ll extend the diagram.

## Design goals and constraints

- Clear ownership per service (no shared DB tables, no distributed transactions)
- Fast reads via the Aggregator; safe writes via the Orchestrator and sagas
- Async decoupling using Kafka; sync only where it adds user value
- Operable locally (docker-compose) and in k8s with minimal toggles
- Observability from day 1: metrics + traces and lightweight logging

## Services and responsibilities

- API Gateway: single entry point, method-aware routing to the right BFF
- BFF Aggregator (read): composes view models across services for client UIs
- BFF Orchestrator (write): validates, coordinates multi-step domain flows, emits/consumes saga updates
- Order Service: owns order lifecycle, persists orders, publishes OrderCreated, emits SagaCompleted on terminal states
- Inventory Service: owns product stock, reserves/deducts inventory, emits InventoryReservationCompleted

## Why two BFFs?

Separating read vs write paths lets us scale them independently. Reads are cacheable and I/O bound; writes involve coordination and transactional semantics. This separation also simplifies incident handling (e.g., throttling writes while keeping reads responsive).

## Saga, outbox, and topics

- Outbox pattern ensures a domain change and its integration event are persisted atomically, then published asynchronously by a background publisher
- Topics (configurable): `order.created`, `inventory.reservation.completed`, `saga.completed`, `inventory.deduct`
- Each step is idempotent where possible; retries/backoff are controlled via `saga.outbox.*` settings

## Data and storage

- Postgres with separate schemas: `orderdb`, `inventorydb`
- R2DBC for reactive database access and backpressure-friendly pipelines
- Entities are small and explicit; equality and mutability are controlled to avoid subtle persistence bugs

## Discovery and routing

- Eureka for registration and discovery
  - Dashboard (UI):
    - Docker Compose: exposed ONLY via API Gateway at http://localhost:8080/eureka/ (the Eureka container port is not published to host)
    - Inside Docker network (service-to-service): http://eureka-server:8761
  - Registry endpoint (`defaultZone` used by clients):
    - Docker containers: `http://eureka-server:8761/eureka/` (set via `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`)
    - Local host (only if you run a standalone Eureka outside of compose): `http://localhost:8761/eureka/`
  - Note (Kubernetes): this repo does not provision a Eureka Server in `k8s/`. If you deploy one (e.g., as `eureka-server` Service on port 8761), point all services at `http://eureka-server:8761/eureka/`.
- Spring Cloud Gateway uses discovery to route to `bff-aggregator` and `bff-orchestrator` based on HTTP method and path. It also exposes the Eureka dashboard under `/eureka/**` by forwarding to the Eureka service.
- Gateway proxies Swagger endpoints for both BFFs:
  - `/aggregator/swagger-ui.html` → BFF Aggregator Swagger UI
  - `/orchestrator/swagger-ui.html` → BFF Orchestrator Swagger UI
  - API docs are also accessible via `/aggregator/v3/api-docs` and `/orchestrator/v3/api-docs`

## Security and resilience (baseline and roadmap)

- Baseline: property-based secrets, per-service schemas, input validation
- Roadmap: mTLS via service mesh, RBAC policies, token-based auth at the gateway (opaque or JWT), rate limiting and circuit breaking at the edge, idempotency keys for writes

## Local development (docker-compose)

Spin everything up locally, including Kafka and Postgres. The services read database and bootstrap settings from environment variables.

```bash
# from project root
docker-compose build
docker-compose up
```

Endpoints (Compose)
- API Gateway: http://localhost:8080
- Eureka Dashboard (via Gateway only): http://localhost:8080/eureka/
- Business APIs (gateway only):
  - Orders: GET/HEAD routed to BFF Aggregator; POST/PUT/PATCH/DELETE routed to BFF Orchestrator under `/api/orders/**`
  - Inventory: GET/HEAD routed to BFF Aggregator; mutations routed to BFF Orchestrator under `/api/inventory/**`
- Swagger (gateway only):
  - Aggregator UI/docs: `/aggregator/swagger-ui.html`, `/aggregator/v3/api-docs`
  - Orchestrator UI/docs: `/orchestrator/swagger-ui.html`, `/orchestrator/v3/api-docs`
Note: Individual service container ports remain internal and are not exposed on the host in Compose; all external traffic flows through the API Gateway.
- Prometheus metrics: /actuator/prometheus on each service
- Swagger UI (via API Gateway - recommended):
  - BFF Aggregator: http://localhost:8080/aggregator/swagger-ui.html
  - BFF Orchestrator: http://localhost:8080/orchestrator/swagger-ui.html
Direct UI access per service is disabled in Compose; use the API Gateway URLs above.

## Kubernetes deployment (k8s/)

1) Build and push images

```bash
docker build -t your-registry/order-service:latest ./order-service
docker build -t your-registry/inventory-service:latest ./inventory-service
docker build -t your-registry/api-gateway:latest ./api-gateway
docker build -t your-registry/bff-aggregator:latest ./bff-aggregator
docker build -t your-registry/bff-orchestrator:latest ./bff-orchestrator
docker push your-registry/order-service:latest
docker push your-registry/inventory-service:latest
docker push your-registry/api-gateway:latest
docker push your-registry/bff-aggregator:latest
docker push your-registry/bff-orchestrator:latest
```

2) Update image references in `k8s/*.yaml` and apply

```bash
kubectl apply -f k8s/
```

### Low-stock monitoring and dynamic threshold

The `inventory-service` supports both a per-product threshold (`products.low_stock_threshold` column mapped to `Product.lowStockThreshold`) and a global fallback threshold managed via a Kubernetes `ConfigMap` (`inventory.lowStockThreshold`).

Mechanism:
- A `ConfigMap` mounts an `application.yml` fragment at `/config`.
- `spring.config.import=optional:file:/config/` plus the env var `SPRING_CONFIG_ADDITIONAL_LOCATION=/config/` ensure Spring loads the external file.
- `InventoryProperties` (`@ConfigurationProperties(prefix="inventory")`) binds the global value (default 10 if unset).
- When deducting stock we compute an effective threshold: product-specific if present, else the global fallback.
- WARN logs fire whenever post-deduction `currentStock <= effectiveThreshold`, giving operators an actionable signal.

Why both? Per-product thresholds allow tailored alerts (e.g., high-volume SKUs) while a global fallback keeps behavior sane without forcing the caller to always set one.

### Preventing overselling under concurrency

- Original approach used read‑modify‑write, susceptible to lost updates.
- Refactored to an atomic conditional SQL update:
  `UPDATE products SET current_stock = current_stock - :quantity WHERE id = :id AND current_stock >= :quantity`.
- Implemented via a reactive repository method `deductStockIfAvailable` returning affected row count.
- If 0 rows update, the use case emits an `IllegalStateException` (insufficient stock) without a second select/update race.
- After a successful decrement we re-fetch the product to log low-stock status using the effective threshold logic above.

This preserves correctness with minimal locking contention and no need for pessimistic locks or an explicit version column.

### Lombok `@Data` not added to all entity models

Short answer: control, identity, and tooling.

- R2DBC + generated IDs: Entities depend on immutable identifiers populated by the database. `@Data` would generate `equals/hashCode` for every field, which can break identity before IDs are set and confuse change detection.
- Selective mutability and business logic: Some fields are read-only after construction or include computed accessors (e.g., `isLowStock`). `@Data` would generate setters for everything unless constrained by more annotations.
- Incremental builds/tooling: With MapStruct and reactive repos, Lombok-generated accessors occasionally cause incremental build hiccups. Plain Java accessors are the least surprising.
- Explicit equals/hashCode: Aggregates taking part in sagas typically use identifier-based equality (or avoid overrides). `@Data`’s defaults include mutable fields like `payload`, which we avoid.

If desired, we can still use targeted Lombok annotations — `@Getter`, `@Setter`, `@EqualsAndHashCode(onlyExplicitlyIncluded = true)` — to reduce boilerplate without losing control.