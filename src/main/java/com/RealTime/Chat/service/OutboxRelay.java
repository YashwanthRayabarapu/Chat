package com.RealTime.Chat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Publishes committed outbox rows to Kafka.
 *
 * <p>Each poll is a short, autocommitted statement chain: claim rows, send to
 * Kafka with no database connection/transaction held, then mark the results.
 * A DB-backed leader lock makes the relay a singleton even if several nodes
 * are configured with relay-enabled=true, which keeps per-room publish order.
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

    @Value("${app.outbox.claim-timeout-seconds:60}")
    private long claimTimeoutSeconds;

    @Value("${app.outbox.leader-lock-seconds:300}")
    private long leaderLockSeconds;

    @Value("${app.outbox.node-id:${HOSTNAME:local}}")
    private String nodeId;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:200}")
    public void publishPending() {
        if (!acquireLeader()) {
            return;
        }

        try {
            List<PendingEvent> events = claimBatch();
            if (events.isEmpty()) {
                return;
            }

            List<Long> published = new ArrayList<>();
            List<Object[]> failed = new ArrayList<>();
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
                    published.add(event.id());
                } catch (Exception ex) {
                    log.warn("Failed to publish outbox event {}; will retry", event.id(), ex);
                    failed.add(new Object[]{String.valueOf(ex.getMessage()), event.id()});
                }
            }

            if (!published.isEmpty()) {
                jdbcTemplate.batchUpdate("""
                                UPDATE outbox_events
                                SET published_at = NOW(), last_error = NULL,
                                    locked_at = NULL, locked_by = NULL
                                WHERE id = ?
                                """, new BatchPreparedStatementSetter() {
                            @Override
                            public void setValues(PreparedStatement ps, int i) throws SQLException {
                                ps.setLong(1, published.get(i));
                            }

                            @Override
                            public int getBatchSize() {
                                return published.size();
                            }
                        });
            }

            if (!failed.isEmpty()) {
                jdbcTemplate.batchUpdate("""
                                UPDATE outbox_events
                                SET last_error = ?, locked_at = NULL, locked_by = NULL
                                WHERE id = ?
                                """, failed);
            }

            // Extend the lease to cover the work actually performed.
            jdbcTemplate.update("""
                            UPDATE outbox_relay_lock
                            SET locked_until = NOW() + (?::bigint * INTERVAL '1 second')
                            WHERE id = 1 AND locked_by = ?
                            """, leaderLockSeconds, nodeId);
        } finally {
            releaseLeader();
        }
    }

    private boolean acquireLeader() {
        try {
            jdbcTemplate.queryForObject("""
                            UPDATE outbox_relay_lock
                            SET locked_by = ?, locked_until = NOW() + (?::bigint * INTERVAL '1 second')
                            WHERE id = 1
                              AND (locked_by IS NULL OR locked_until IS NULL OR locked_until < NOW())
                            RETURNING id
                            """, Integer.class, nodeId, leaderLockSeconds);
            return true;
        } catch (EmptyResultDataAccessException ex) {
            return false;
        }
    }

    private void releaseLeader() {
        jdbcTemplate.update("""
                        UPDATE outbox_relay_lock
                        SET locked_by = NULL, locked_until = NULL
                        WHERE id = 1 AND locked_by = ?
                        """, nodeId);
    }

    private List<PendingEvent> claimBatch() {
        return jdbcTemplate.query("""
                        WITH claimed AS (
                            SELECT id
                            FROM outbox_events
                            WHERE published_at IS NULL
                              AND attempts < ?
                              AND (locked_at IS NULL OR locked_at < NOW() - (?::bigint * INTERVAL '1 second'))
                            ORDER BY id
                            LIMIT ?
                            FOR UPDATE SKIP LOCKED
                        )
                        UPDATE outbox_events o
                        SET locked_at = NOW(), locked_by = ?, attempts = o.attempts + 1
                        FROM claimed c
                        WHERE o.id = c.id
                        RETURNING o.id, o.topic, o.partition_key, o.payload::text
                        """,
                (rs, rowNum) -> new PendingEvent(
                        rs.getLong("id"),
                        rs.getString("topic"),
                        rs.getString("partition_key"),
                        rs.getString("payload")),
                maxAttempts, claimTimeoutSeconds, batchSize, nodeId);
    }

    private record PendingEvent(long id, String topic, String partitionKey, String payload) {
    }
}
