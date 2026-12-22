package com.deepak.banking.payment;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Boundary validation for payments, applied before an event is accepted.
 * Keeps invalid payments out of Kafka and the outbox entirely, rather than
 * relying on downstream consumers to reject them.
 */
@Component
public class PaymentValidator {

  public static final Set<String> SUPPORTED_CURRENCIES = Set.of("USD", "EUR");

  public void validate(PaymentEvent event) {
    if (event == null) {
      throw new IllegalArgumentException("payment event must not be null");
    }
    validate(event.paymentId(), event.accountId(), event.amount(), event.currency());
  }

  public void validate(String paymentId, String accountId, BigDecimal amount,
      String currency) {
    requireNotBlank(paymentId, "paymentId");
    requireNotBlank(accountId, "accountId");
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("amount must be greater than zero");
    }
    if (currency == null
        || !SUPPORTED_CURRENCIES.contains(currency.trim().toUpperCase(Locale.ROOT))) {
      throw new IllegalArgumentException(
          "currency must be one of " + SUPPORTED_CURRENCIES + ": " + currency);
    }
  }

  public boolean isValid(PaymentEvent event) {
    try {
      validate(event);
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  private static void requireNotBlank(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " must not be blank");
    }
  }
}
