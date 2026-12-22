package com.deepak.banking.payment;

import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Transactional-outbox relay.
 *
 * <p>PaymentService writes the business change and an {@link OutboxEvent} in the
 * same database transaction. This relay later publishes unpublished rows to
 * Kafka and only then marks them published. A crash between the Kafka ack and
 * the database update can therefore redeliver an event, so delivery is
 * at-least-once and consumers must be idempotent (keyed by aggregate id).
 */
@Component
@EnableScheduling
public class OutboxRelay {

  private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

  private final OutboxRepository outboxRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;
  private final String topic;

  public OutboxRelay(OutboxRepository outboxRepository,
      KafkaTemplate<String, String> kafkaTemplate,
      @Value("${banking.outbox.topic:payment-events}") String topic) {
    this.outboxRepository = outboxRepository;
    this.kafkaTemplate = kafkaTemplate;
    this.topic = topic;
  }

  @Scheduled(
      fixedDelayString = "${banking.outbox.relay-delay-ms:5000}",
      initialDelayString = "${banking.outbox.relay-initial-delay-ms:15000}")
  public void publishUnpublished() {
    relayOnce();
  }

  /** Publishes one batch in creation order; returns how many were marked published. */
  public int relayOnce() {
    List<OutboxEvent> pending =
        outboxRepository.findByPublishedFalseOrderByCreatedAtAsc();
    int published = 0;
    for (OutboxEvent event : pending) {
      try {
        // Wait for the broker ack before marking published; keying by
        // aggregate id keeps events for one payment in partition order.
        kafkaTemplate.send(topic, event.getAggregateId(), event.getPayload())
            .get(10, TimeUnit.SECONDS);
        event.markPublished();
        outboxRepository.save(event);
        published++;
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        log.warn("Outbox relay interrupted; {} event(s) remain unpublished",
            pending.size() - published);
        break;
      } catch (Exception e) {
        // Leave the row unpublished so a later run retries it.
        log.warn("Failed to publish outbox event {} ({}); will retry",
            event.getAggregateId(), event.getEventType(), e);
      }
    }
    if (published > 0) {
      log.info("Published {} outbox event(s) to {}", published, topic);
    }
    return published;
  }
}
