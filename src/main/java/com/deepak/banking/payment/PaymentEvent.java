package com.deepak.banking.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Immutable payment event; paymentId is the idempotency key. */
public record PaymentEvent(String paymentId, String accountId, BigDecimal amount, String currency, Instant occurredAt) {

    public PaymentEvent {
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(amount, "amount");
        if (currency == null || currency.isBlank()) {
            currency = "USD";
        }
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
    }
}
