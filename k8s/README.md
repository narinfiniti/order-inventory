External infrastructure (Docker Desktop)

Postgres: localhost:5433 (cluster uses kubernetes.docker.internal:5433)
Kafka: localhost:9092 (ZooKeeper 2181) (cluster uses kubernetes.docker.internal:9092)
Redis: localhost:6379 (cluster uses kubernetes.docker.internal:6379)

In-cluster deployments

Only application services (api-gateway, bff-aggregator, bff-orchestrator, order-service, inventory-service) and eureka-server run in the cluster.
Stateful infra (Kafka/ZooKeeper/Postgres/Redis) is external

Files

api-gateway.yaml, bff-*.yaml, order-service.yaml, inventory-service.yaml, eureka.yaml: application & discovery layer.
configmap.yaml: inventory ConfigMap fragment mounted at /config.
db-secret.yaml: external Postgres R2DBC URLs & credentials (no in-cluster Postgres)

Usage

1. Start external infra with docker-compose at repo root.
2. Build & push service images (or load into cluster).
3. Apply manifests:
  kubectl apply -f k8s/
4. API ingress via api-gateway Service only.
