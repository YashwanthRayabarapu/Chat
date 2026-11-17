package com.RealTime.Chat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Publishes committed outbox rows to Kafka. Enable this on exactly one node:
 * SKIP LOCKED prevents two relays from claiming the same row, but two relays
 * could still publish two messages of the same room out of order.
 */
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnExpression("'${app.messaging.mode:local}'.equals('kafka') and ${app.outbox.relay-enabled:false}")
public class OutboxRelay {

    private final JdbcTemplate jdbcTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.outbox.batch-size:100}")
    private int batchSize;

    @Value("${app.outbox.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.outbox.publish-timeout-seconds:5}")
    private long publishTimeoutSeconds;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:200}")
    @Transactional
    public void publishPending() {
        List<PendingEvent> events = jdbcTemplate.query("""
                        SELECT id, topic, partition_key, payload::text
                        FROM outbox_events
                        WHERE published_at IS NULL AND attempts < ?
                        ORDER BY id
                        LIMIT ?
                        FOR UPDATE SKIP LOCKED
                        """,
                (rs, rowNum) -> new PendingEvent(
                        rs.getLong("id"),
                        rs.getString("topic"),
                        rs.getString("partition_key"),
                        rs.getString("payload")),
                maxAttempts, batchSize);

        if (events.isEmpty()) {
            return;
        }

        List<CompletableFuture<?>> futures = new ArrayList<>(events.size());
        for (PendingEvent event : events) {
            ProducerRecord<String, String> record =
                    new ProducerRecord<>(event.topic(), event.partitionKey(), event.payload());
            futures.add(kafkaTemplate.send(record));
        }

        for (int i = 0; i < events.size(); i++) {
            PendingEvent event = events.get(i);
            try {
                futures.get(i).get(publishTimeoutSeconds, TimeUnit.SECONDS);
                jdbcTemplate.update("""
                                UPDATE outbox_events
                                SET published_at = NOW(), last_error = NULL
                                WHERE id = ?
                                """, event.id());
            } catch (Exception ex) {
                String reason = String.valueOf(ex.getMessage());
                log.warn("Failed to publish outbox event {}; will retry", event.id(), ex);
                jdbcTemplate.update("""
                                UPDATE outbox_events
                                SET attempts = attempts + 1, last_error = ?
                                WHERE id = ?
                                """, reason, event.id());
            }
        }
    }

    private record PendingEvent(long id, String topic, String partitionKey, String payload) {
    }
}
