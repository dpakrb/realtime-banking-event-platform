package com.deepak.banking.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Consumes terminal payment events and notifies the customer.
 *
 * <p>Delivery is at-least-once, so handling is idempotent by payment id:
 * a redelivered event must not send a second notification.
 *
 * <p>Dead-letter queue (DLQ): the listener container is configured with a
 * {@code DefaultErrorHandler} + {@code DeadLetterPublishingRecoverer} using
 * exponential backoff. After retries are exhausted, the poison record is
 * published to {@code payment-events.DLT} (with original topic/offset
 * headers) instead of blocking the partition, and is replayed manually
 * after the root cause is fixed. Offsets are acknowledged manually, only
 * after the notification is durably recorded.
 */
@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final NotificationSender sender;
    private final ProcessedEventRepository processed;

    public NotificationConsumer(NotificationSender sender,
                                ProcessedEventRepository processed) {
        this.sender = sender;
        this.processed = processed;
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-service")
    public void onPaymentEvent(PaymentEvent event, Acknowledgment ack) {
        if (processed.existsById(event.paymentId())) {
            log.debug("Duplicate event for payment {}, skipping", event.paymentId());
            ack.acknowledge();
            return;
        }

        sender.notifyCustomer(event);
        processed.save(new ProcessedEvent(event.paymentId()));
        ack.acknowledge();
    }

    /** Terminal payment event emitted by the payment saga. */
    public record PaymentEvent(String paymentId, String accountId,
                               String status, String message) { }
}
