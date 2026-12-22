# Real-Time Banking Event Platform
**Java 21 • Spring Boot 3 • Kafka • PostgreSQL • Redis • Kubernetes • OpenTelemetry**

Portfolio-grade, event-driven banking platform by Deepak Ranabhatt — Senior/Staff Backend Engineer, Tampa FL Remote.
Built from production patterns used in bank payment and account-summary systems: idempotency, transactional outbox, saga compensation, CQRS read models, fraud checks, rate limiting, and observability.

## Why this project
Banks cannot double-charge, lose payments, or show stale balances. This platform shows how to guarantee exactly-once business effect on at-least-once Kafka delivery, keep read latency low, and trace every payment end to end.

## Architecture
```mermaid
flowchart LR
 Client-->Gateway[API Gateway JWT + Redis Rate Limit]
 Gateway-->Payment[Payment Service]
 Payment-->|Outbox|Kafka[(Kafka)]
 Kafka-->Fraud[Fraud Service]
 Kafka-->Account[Account Service CQRS]
 Kafka-->Notify[Notification Service]
 Payment-->PG[(PostgreSQL)]
 Account-->Redis[(Redis Cache)]
 Payment-->OTel[OpenTelemetry/Prometheus/Grafana]
```
## Services
| Service | Responsibility |
|---|---|
| payment-service | Idempotent payment intake, outbox, saga start |
| fraud-service | Velocity/device risk scoring, approve/review/block |
| account-service | CQRS balance read model, Caffeine+Redis cache |
| notification-service | Email/SMS/push event consumers, DLQ |
| api-gateway | JWT RS256, token-bucket rate limit |

## Patterns demonstrated
Transactional Outbox • Saga compensation • Idempotent consumer • CQRS • Event-carried state transfer • Dead-letter topic + retry • Circuit breaker • Cache-aside/stampede protection • ADR documentation • CI with GitHub Actions • Docker Compose • Kubernetes manifests • Load-test plan (k6)

## Run locally
```bash
docker compose up -d
mvn -pl services/payment-service spring-boot:run
curl -X POST localhost:8080/api/payments -H 'Content-Type: application/json' -d '{"paymentId":"p1","accountId":"a1","amount":10,"currency":"USD"}'
```
Duplicate request returns DUPLICATE_IGNORED — no double charge.

## Trade-offs
See docs/adr/. Key choice: outbox over dual-write; choreography saga over distributed XA; Redis cache-aside over read-through for balance freshness control.
