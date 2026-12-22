# Real-Time Banking Event Platform
**Java 21 • Spring Boot 3.3 • Kafka • PostgreSQL/H2 • JPA • GitHub Actions**

Event-driven banking platform by Deepak Ranabhatt — Senior/Staff Backend Engineer, Tampa, FL Remote.
Shows production payment patterns: idempotency, transactional outbox, fraud checks, CQRS account summary, Kafka notifications, and CI-verified tests.

![CI](https://github.com/dpakrb/realtime-banking-event-platform/actions/workflows/ci.yml/badge.svg)

## Architecture
```mermaid
flowchart LR
 Client-->API[Payment REST API]
 API-->Payment[PaymentService]
 Payment-->DB[(PostgreSQL / H2)]
 Payment-->Outbox[Outbox Table]
 Outbox-->Kafka[(Kafka payment-events)]
 Kafka-->Notify[Notification Consumer]
 Payment-->Fraud[FraudService]
 API-->Account[Account Summary CQRS]
```
## Implemented
- Idempotent payment intake: paymentId is primary key, duplicates ignored
- Transactional Outbox: payment + event saved in same DB transaction
- Fraud check before processing
- CQRS-style account summary read model
- Kafka notification consumer with DLQ design in ADR
- Actuator health/metrics, Docker Compose for Kafka/Postgres/Redis
- Unit tests + GitHub Actions CI (green)

## Roadmap
Saga compensation, Redis cache-aside, JWT gateway/rate limiting, OpenTelemetry tracing, Kubernetes manifests, k6 load tests.

## Run
```bash
git clone https://github.com/dpakrb/realtime-banking-event-platform.git
cd realtime-banking-event-platform
mvn test
mvn spring-boot:run
curl -X POST localhost:8080/api/payments -H 'Content-Type: application/json' -d '{"paymentId":"p1","accountId":"a1","amount":10,"currency":"USD"}'
```
Send same request again: duplicate is ignored, no double charge.
With Kafka: `docker compose up -d` then `KAFKA_ENABLED=true mvn spring-boot:run`

## Design decisions
See `docs/adr/` — Outbox over dual-write, choreography saga over XA.

Author: Deepak Ranabhatt | github.com/dpakrb | Tampa, FL Remote
