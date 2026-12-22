# ADR-001: Transactional Outbox for Reliable Event Publishing

## Status
Accepted

## Context
Payment and account services must update their database and publish a Kafka event atomically. Publishing directly to Kafka inside a database transaction creates a dual-write problem: the database can commit while Kafka fails (lost event), or Kafka can succeed while the database rolls back (phantom event). In banking, either failure breaks downstream balances, fraud checks, and notifications.

## Decision
Use the transactional outbox pattern:

1. In one local database transaction, write the business row and an `outbox_event` row (aggregate id, event type, JSON payload, created-at, published-at).
2. A relay (polling publisher or Debezium CDC) reads unpublished outbox rows, publishes them to Kafka keyed by aggregate id for ordering, then marks them published.
3. Consumers are idempotent (deduplicate by event/payment id), because delivery is at-least-once, not exactly-once.

## Consequences
- No lost or phantom events relative to committed state.
- Small publishing latency and an extra table to index, prune, and monitor (alert on oldest unpublished row).
- Consumers must tolerate duplicates and out-of-order delivery across aggregates.

## Alternatives Considered
- Dual write to DB + Kafka: rejected, not atomic.
- Two-phase commit / XA across DB and Kafka: rejected, poor availability and Kafka does not participate as an XA resource.
