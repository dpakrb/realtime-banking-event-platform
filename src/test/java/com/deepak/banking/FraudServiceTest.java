package com.deepak.banking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.deepak.banking.fraud.FraudService;
import com.deepak.banking.payment.PaymentEvent;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class FraudServiceTest {

  private final FraudService fraudService = new FraudService();

  private PaymentEvent payment(String amount) {
    return new PaymentEvent(
        "pay-1", "acct-1", new BigDecimal(amount), "USD", Instant.now());
  }

  @Test
  void normalPaymentIsNotSuspicious() {
    assertFalse(fraudService.isSuspicious(payment("250.00")));
  }

  @Test
  void paymentAtThresholdIsNotSuspicious() {
    assertFalse(fraudService.isSuspicious(payment("10000")));
  }

  @Test
  void paymentAboveThresholdIsSuspicious() {
    assertTrue(fraudService.isSuspicious(payment("10000.01")));
    assertTrue(fraudService.isSuspicious(payment("50000")));
  }

  @Test
  void nonPositiveAmountIsSuspicious() {
    assertTrue(fraudService.isSuspicious(payment("0")));
    assertTrue(fraudService.isSuspicious(payment("-10.00")));
  }

  @Test
  void nullEventIsRejected() {
    assertThrows(NullPointerException.class, () -> fraudService.isSuspicious(null));
  }
}
