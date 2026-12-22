package com.deepak.banking.payment;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entry point for initiating payments.
 *
 * <p>Idempotency: the client supplies the payment id (idempotency key). If a
 * payment with that id already exists, the existing payment is returned
 * unchanged instead of creating a duplicate, so client retries and
 * at-least-once redelivery are safe.
 *
 * <p>The payment row and its {@code PaymentInitiated} outbox event are
 * written in one local transaction (see docs/adr/ADR-001-outbox.md); a relay
 * publishes the outbox event to Kafka.
 */
@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final OutboxRepository outbox;

    public PaymentService(PaymentRepository payments, OutboxRepository outbox) {
        this.payments = payments;
        this.outbox = outbox;
    }

    @Transactional
    public Payment initiatePayment(UUID paymentId, String fromAccountId,
                                   String toAccountId, BigDecimal amount,
                                   String currency) {
        Objects.requireNonNull(paymentId, "paymentId (idempotency key) is required");
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }

        // Idempotent replay: same id -> return the original payment.
        if (payments.existsById(paymentId)) {
            return payments.findById(paymentId).orElseThrow();
        }

        Payment payment = Payment.initiated(paymentId, fromAccountId, toAccountId,
                amount, currency);
        payments.save(payment);
        outbox.save(OutboxEvent.paymentInitiated(payment));
        return payment;
    }
}
