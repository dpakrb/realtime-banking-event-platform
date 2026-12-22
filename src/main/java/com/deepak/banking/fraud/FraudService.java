package com.deepak.banking.fraud;

import com.deepak.banking.payment.PaymentEvent;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FraudService {

    private static final Logger log = LoggerFactory.getLogger(FraudService.class);
    private static final BigDecimal HIGH_VALUE_THRESHOLD = new BigDecimal("10000.00");

    /** Simple rule-based check; replace with a model/rules engine in production. */
    public boolean isSuspicious(PaymentEvent event) {
        boolean suspicious = event.amount().signum() <= 0
                || event.amount().compareTo(HIGH_VALUE_THRESHOLD) > 0;
        if (suspicious) {
            log.warn("Suspicious payment {} amount {} {}", event.paymentId(), event.amount(), event.currency());
        }
        return suspicious;
    }
}
