package com.example.order_checkout.outbox;

import com.example.order_checkout.config.KafkaConfig;
import com.example.order_checkout.entity.OutboxEvent;
import com.example.order_checkout.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Every 5 seconds: reads outbox rows not sent yet, sends each one to Kafka,
 * then marks it as published. If Kafka is down, the rows just wait for the next run,
 * so no event (and no confirmation email) is ever lost.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private static final long SEND_TIMEOUT_SECONDS = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();

        for (OutboxEvent event : events) {
            try {
                send(event);
                event.setPublishedAt(Instant.now()); // saved when the transaction ends
                log.info("Published {} for order {}", event.getEventType(), event.getOrderId());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException e) {
                // Kafka is down or slow: stop here and try again on the next run
                log.warn("Could not publish outbox event {}: {}", event.getEventId(), e.getMessage());
                return;
            }
        }
    }

    /** Sends one event and waits until Kafka says it got it. */
    private void send(OutboxEvent event) throws InterruptedException, ExecutionException, TimeoutException {
        // Key = order id, so all events for one order stay in order
        ProducerRecord<String, String> record = new ProducerRecord<>(
                KafkaConfig.ORDER_EVENTS_TOPIC,
                String.valueOf(event.getOrderId()),
                event.getPayload());

        // Headers: the Notification service uses eventId to skip duplicates
        record.headers().add("eventId", event.getEventId().toString().getBytes(StandardCharsets.UTF_8));
        record.headers().add("eventType", event.getEventType().getBytes(StandardCharsets.UTF_8));

        kafkaTemplate.send(record).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }
}
