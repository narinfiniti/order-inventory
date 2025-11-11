# Order-Inventory Microservices

A pragmatic microservices system for Orders and Inventory built with Spring Boot 3, Spring Cloud, and Kafka. It demonstrates read/write separation with two BFFs, saga orchestration with the outbox pattern, reactive persistence with Postgres R2DBC, and production-friendly packaging for Kubernetes.

Overview
- Services:
  - API Gateway (Spring Cloud Gateway) — unified entry point with method-aware routing, Redis-backed rate limiting, and Swagger proxying.
  - BFF Aggregator (reads) — composes read models by calling Order and Inventory.
  - BFF Orchestrator (writes/sagas) — coordinates state-changing flows and sagas.
  - Order Service — create/query/update orders; publishes OrderCreated events.
  - Inventory Service — manage products, deduct stock, low-stock warnings.
- Features:
  - Spring Boot 3.2 + Spring Cloud 2023, WebFlux across services
  - Reactive Postgres via R2DBC (no blocking JPA)
  - Kafka-based saga with Outbox pattern; idempotent steps and retries
  - Service discovery via Eureka; Gateway routes GET→Aggregator, mutating→Orchestrator
  - API Gateway rate limiting backed by Redis (per-client IP throttling)
  - Observability: Actuator + Micrometer (Prometheus), optional OpenTelemetry Java agent
  - Swagger/OpenAPI for both BFFs (springdoc)
  - Containerization: Docker multi-stage builds + `docker-compose` for local
  - Kubernetes manifests in `k8s/` (replicas, probes, ConfigMap for dynamic thresholds)

Repository structure
- `api-gateway/` — Spring Cloud Gateway; the only public ingress (routes, rate limit, Swagger proxy)
- `bff-aggregator/` — read-optimized BFF composing views from domain services
- `bff-orchestrator/` — write/saga BFF coordinating state changes (Kafka + REST)
- `order-service/` — order lifecycle, outbox publisher, R2DBC (orderdb)
- `inventory-service/` — product stock, atomic deductions, low-stock threshold, R2DBC (inventorydb)
- `shared/` — shared contracts/utilities
- `k8s/` — Kubernetes manifests
- `docker-compose.yml` — local runtime (DB, Kafka, Redis, Eureka, services)
- `docs/architecture.md` — architecture and flows

Quick start — local (docker-compose)
1. Build images and start local services (Linux / Docker Desktop / WSL/based shell):

```bash
# from project root
docker-compose build
docker-compose up
```

2. Public HTTP surface (API Gateway ONLY)
External clients interact **exclusively** with the API Gateway. BFFs and domain microservices (Order, Inventory) are private and reachable only through the BFF layer.

Public (via gateway):
- Entry point: `http://localhost:8080`
- Eureka dashboard (proxied): `http://localhost:8080/eureka/`
- Business APIs:
  - Orders: `GET /api/orders/**` (Aggregator), `POST|PUT|PATCH|DELETE /api/orders/**` (Orchestrator)
  - Inventory: `GET /api/inventory/**` (Aggregator), `POST|PUT|PATCH|DELETE /api/inventory/**` (Orchestrator)
- Swagger / OpenAPI (proxied):
  - Aggregator UI: `http://localhost:8080/aggregator/swagger-ui.html`
  - Aggregator docs: `http://localhost:8080/aggregator/v3/api-docs`
  - Orchestrator UI: `http://localhost:8080/orchestrator/swagger-ui.html`
  - Orchestrator docs: `http://localhost:8080/orchestrator/v3/api-docs`

Private (NOT directly accessible):
- `bff-aggregator`, `bff-orchestrator`, `order-service`, `inventory-service` container ports/service endpoints
- Actuator endpoints for individual services (scrape internally: `/actuator/prometheus`)

Do **not** expose individual microservices or BFFs directly in Kubernetes; publish only the gateway Service.

### Service discovery (Eureka) URLs & routing

Eureka has two relevant URL forms:

| Purpose | Local host (non‑Docker) | Inside Docker network | Via API Gateway |
|---------|-------------------------|-----------------------|-----------------|
| Dashboard (UI) | (not exposed by compose) | http://eureka-server:8761 (internal only) | http://localhost:8080/eureka/ |
| Registry (defaultZone) | http://localhost:8761/eureka/ (if you run Eureka yourself) | http://eureka-server:8761/eureka/ | n/a |

Notes:
* In source `application.yml` we point `eureka.client.serviceUrl.defaultZone` to `http://localhost:8761/eureka/` for running services directly on your machine (if you start a standalone Eureka).
* In `docker-compose.yml` each service overrides this via the env var `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/` so containers register using the internal Docker DNS name.
* The API Gateway exposes the Eureka dashboard and is the ONLY public path under compose, via the route id `eureka-server` at `http://localhost:8080/eureka/`.
* Service-to-service routing at the gateway uses logical names via Spring Cloud `lb://<service>` URIs; discovery locator lowercases IDs (`api-gateway`, `bff-aggregator`, `bff-orchestrator`, `order-service`, `inventory-service`).
* When deploying to Kubernetes you must supply a Eureka Server (not included in `k8s/`). After deploying it with a Service named (for example) `eureka-server` on port 8761, set `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/` in each Deployment spec.

Health & visibility quick checks (compose - gateway only):
```bash
# Reach dashboard via gateway (only public access)
curl -I http://localhost:8080/eureka/
# Verify a registered application JSON (example for inventory-service)
curl http://localhost:8080/eureka/apps/inventory-service | grep -i status
# Sample read (orders) through aggregator routing
curl -I http://localhost:8080/api/orders
# Sample write (order creation) through orchestrator routing
curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productId":"demo","quantity":1}'
```

Local infrastructure started by docker-compose
- PostgreSQL: available at `localhost:5433` (logical DBs `orderdb` and `inventorydb`). Services use the `SPRING_R2DBC_*` envs for R2DBC connection.
- Kafka: available at `localhost:9092` (zookeeper at 2181).
- Redis: available at `localhost:6379`. The API Gateway uses it for per-client rate limiting; change limits with `GATEWAY_RATE_LIMIT_*` env vars.

Config & thresholds
- The Inventory service supports per-product threshold and a global fallback threshold via ConfigMap.
- Kubernetes mounts `k8s/configmap.yaml` at `/config` and the app imports it with:
  - `spring.config.import=optional:file:/config/` (in `inventory-service/application.yml`)
  - `SPRING_CONFIG_ADDITIONAL_LOCATION=/config/` (env in `k8s/inventory-service.yaml`)
- Effective threshold = `product.lowStockThreshold` if set, otherwise `inventory.lowStockThreshold` from ConfigMap (default 10). WARN logs are emitted when `currentStock <= effectiveThreshold` after deduction.

Concurrency & correctness
- Stock deduction uses an atomic conditional update:
  `UPDATE products SET current_stock = current_stock - :quantity WHERE id = :id AND current_stock >= :quantity`.
- If 0 rows are updated, the service returns an error (insufficient stock). This removes the read‑modify‑write race and prevents overselling.

Swagger
- springdoc OpenAPI is enabled only for BFFs and surfaced through the API Gateway proxy endpoints listed above. No direct service Swagger endpoints are exposed.
  
Direct access to service or BFF UIs is disabled; always use the API Gateway URLs. In Kubernetes, expose only the gateway Service (ClusterIP or appropriate ingress).

Deployment — Kubernetes (external infra via Docker Desktop)
Prereq: Run infra on Docker Desktop. The cluster accesses them via `kubernetes.docker.internal`.
- Postgres: `localhost:5433` → cluster: `kubernetes.docker.internal:5433`
- Kafka: `localhost:9092` (ZooKeeper at 2181) → cluster: `kubernetes.docker.internal:9092`
- Redis: `localhost:6379` → cluster: `kubernetes.docker.internal:6379`

Only application services and Eureka are deployed to Kubernetes; Kafka/ZooKeeper, Postgres, and Redis are NOT deployed in-cluster. The `k8s/` folder includes no Deployments for those; a `db-secrets` Secret holds external R2DBC URLs.

1) Build and push container images to your registry (example uses `some-registry/<service>`):

```bash
# build and push (example)
docker build -t some-registry/order-service:latest ./order-service
docker push some-registry/order-service:latest
# repeat for inventory-service and api-gateway
```

2) Update images in `k8s/*.yaml` to the registry images.
3) Apply manifests:

```bash
kubectl apply -f k8s/
```

Observability
- Each service exposes `/actuator/prometheus` (enabled via Micrometer + Prometheus registry).
- Docker images include the OpenTelemetry Java agent; deploy an OTel Collector / Jaeger and a Prometheus instance in the cluster to collect traces and metrics.

External infrastructure (Docker Desktop):
- Use `docker-compose` to start Postgres, Kafka/ZooKeeper, and Redis locally. The Kubernetes manifests point to them via `kubernetes.docker.internal`. Do not deploy `kafka`, `zookeeper`, or `redis` manifests to the cluster.

Business flows
- Read path — Client → API Gateway → BFF Aggregator → (Order, Inventory) → Aggregated response
- Write path — Client → API Gateway → BFF Orchestrator → Order / Inventory; can complete synchronously or as an async saga
- Saga/outbox — Domain services persist data + outbox in one transaction; publishers flush outbox to Kafka; consumers drive the next steps until completion

 
Files of interest
- `api-gateway/` — gateway module
- `bff-aggregator/`, `bff-orchestrator/` — BFF modules (Swagger-enabled)
- `order-service/`, `inventory-service/` — domain services (R2DBC Postgres); inventory has dynamic threshold & atomic stock deduction
- `shared/` — shared DTOs/outbox abstractions
- `k8s/` — Kubernetes manifests (Deployment, Service, ConfigMap examples)
- `docker-compose.yml` — local composition for quick dev/testing
- `docs/architecture.md` — architecture, flows, design trade-offs (Mermaid)
