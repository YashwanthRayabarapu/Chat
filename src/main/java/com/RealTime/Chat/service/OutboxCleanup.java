package com.RealTime.Chat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes old published outbox rows so the table stays small and fast. */
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.messaging.mode", havingValue = "kafka")
public class OutboxCleanup {

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.outbox.retention-days:7}")
    private int retentionDays;

    @Scheduled(cron = "${app.outbox.cleanup-cron:0 0 3 * * *}")
    public void deletePublished() {
        int deleted = jdbcTemplate.update("""
                        DELETE FROM outbox_events
                        WHERE published_at IS NOT NULL
                          AND published_at < NOW() - (?::int * INTERVAL '1 day')
                        """, retentionDays);
        if (deleted > 0) {
            log.info("Deleted {} published outbox rows older than {} days", deleted, retentionDays);
        }
    }
}
