package com.deepak.banking.payment;

import com.deepak.banking.fraud.FraudService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final OutboxRepository outboxRepository;
    private final FraudService fraudService;

    public PaymentService(PaymentRepository paymentRepository,
                          OutboxRepository outboxRepository,
                          FraudService fraudService) {
        this.paymentRepository = paymentRepository;
        this.outboxRepository = outboxRepository;
        this.fraudService = fraudService;
    }

    /**
     * Idempotent: a paymentId seen before is a no-op. The processed-payment
     * row and the outbox row are written in one transaction, so an event is
     * never lost or emitted for a payment that was rolled back.
     *
     * @return true if newly processed, false if duplicate
     */
    @Transactional
    public boolean process(PaymentEvent event) {
        if (paymentRepository.existsById(event.paymentId())) {
            log.info("Duplicate payment {} ignored", event.paymentId());
            return false;
        }
        if (fraudService.isSuspicious(event)) {
            log.warn("Payment {} flagged for fraud review", event.paymentId());
        }
        paymentRepository.save(ProcessedPayment.from(event));
        String payload = "{\"paymentId\":\"" + event.paymentId()
                + "\",\"accountId\":\"" + event.accountId()
                + "\",\"amount\":" + event.amount()
                + ",\"currency\":\"" + event.currency() + "\"}";
        outboxRepository.save(new OutboxEvent(event.paymentId(), "PaymentProcessed", payload));
        return true;
    }
}
