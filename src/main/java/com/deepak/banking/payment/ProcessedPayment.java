package com.deepak.banking.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** JPA record of a payment already processed; the primary key enforces idempotency. */
@Entity
@Table(name = "processed_payment")
public class ProcessedPayment {

    @Id
    private String paymentId;

    @Column(nullable = false)
    private String accountId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private Instant processedAt;

    protected ProcessedPayment() {
    }

    public ProcessedPayment(String paymentId, String accountId, BigDecimal amount, String currency, Instant processedAt) {
        this.paymentId = paymentId;
        this.accountId = accountId;
        this.amount = amount;
        this.currency = currency;
        this.processedAt = processedAt;
    }

    public static ProcessedPayment from(PaymentEvent event) {
        return new ProcessedPayment(event.paymentId(), event.accountId(), event.amount(), event.currency(), Instant.now());
    }

    public String getPaymentId() { return paymentId; }
    public String getAccountId() { return accountId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public Instant getProcessedAt() { return processedAt; }
}
