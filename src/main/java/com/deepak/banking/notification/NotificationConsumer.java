package com.deepak.banking.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes payment events. The listener does not auto-start
 * (spring.kafka.listener.auto-startup=false), so the app runs without a broker.
 */
@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    @KafkaListener(topics = "payment-events", groupId = "banking-notification-service")
    public void consume(String payload) {
        log.info("Notification for payment event: {}", payload);
    }
}
