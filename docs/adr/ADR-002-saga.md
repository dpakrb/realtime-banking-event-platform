# ADR-002: Choreography-Based Saga for Cross-Service Payments

## Status
Accepted

## Context
A payment spans payment, fraud, account, and notification services, each with its own database. There is no distributed ACID transaction across them, so a failure mid-flow (for example, fraud approves but debiting the account fails) must not leave money reserved forever or a payment marked complete without a debit.

## Decision
Use a choreography-based saga over Kafka events, with compensating transactions:

1. `PaymentInitiated` -> fraud service scores risk and emits `FraudApproved` / `FraudReviewRequired` / `FraudBlocked`.
2. On approval, account service reserves/debits funds and emits `FundsDebited` or `FundsDebitFailed`.
3. Payment service completes on `FundsDebited` (`PaymentCompleted`) or compensates on failure (`PaymentFailed`, releasing any reservation).
4. Notification service reacts to terminal events; it never blocks the money path.

Every step is idempotent (keyed by payment id), events are published via the transactional outbox (ADR-001), and a timeout sweeper compensates sagas stuck past their deadline.

## Consequences
- Eventual consistency: payment status is `PENDING` until the saga reaches a terminal state; clients must poll or subscribe.
- No central orchestrator to deploy, but flow visibility requires correlation ids, structured event logging, and tracing.
- Compensations are business operations (release reservation, refund), not rollbacks, and must themselves be retryable.

## Alternatives Considered
- Orchestration (central saga coordinator): clearer flow, but another stateful service; revisit if steps grow beyond ~5.
- Two-phase commit: rejected, couples availability of all services.
