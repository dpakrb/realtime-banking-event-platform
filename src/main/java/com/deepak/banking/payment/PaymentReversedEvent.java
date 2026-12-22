package com.deepak.banking.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Saga compensation event: undoes a previously processed payment when a later
 * step in the saga fails (for example the ledger posting is rejected or the
 * fraud check flags the payment after debit).
 *
 * <p>Published through the same transactional outbox as {@link PaymentEvent},
 * keyed by {@code paymentId}, so consumers can apply the reversal idempotently
 * and in order relative to the original payment.
 */
public record PaymentReversedEvent(
    String paymentId,
    String accountId,
    BigDecimal amount,
    String currency,
    String reason,
    Instant occurredAt) {

  public PaymentReversedEvent {
    if (paymentId == null || paymentId.isBlank()) {
      throw new IllegalArgumentException("paymentId must not be blank");
    }
    if (accountId == null || accountId.isBlank()) {
      throw new IllegalArgumentException("accountId must not be blank");
    }
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("amount must be greater than zero");
    }
    if (reason == null || reason.isBlank()) {
      throw new IllegalArgumentException("reason must not be blank");
    }
    Objects.requireNonNull(currency, "currency");
    if (occurredAt == null) {
      occurredAt = Instant.now();
    }
  }

  /** Builds the compensating event for an original payment. */
  public static PaymentReversedEvent from(PaymentEvent original, String reason) {
    Objects.requireNonNull(original, "original");
    return new PaymentReversedEvent(
        original.paymentId(),
        original.accountId(),
        original.amount(),
        original.currency(),
        reason,
        Instant.now());
  }
}
