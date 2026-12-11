package com.avee.baskt.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class StaleStockScheduler {

    private static final Logger log = LoggerFactory.getLogger(StaleStockScheduler.class);
    private static final int STALE_AFTER_DAYS = 7;

    private final JdbcTemplate jdbc;

    public StaleStockScheduler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Run every day at 3 AM
    @Scheduled(cron = "0 0 3 * * *")
    public void logStaleStock() {
        try {
            long count = countStaleRows();
            if (count > 0) {
                log.warn("Stale stock: {} inventory rows not updated in {} days", count, STALE_AFTER_DAYS);
            } else {
                log.info("Stale stock check: no stale rows");
            }
        } catch (Exception e) {
            log.error("Stale stock check failed", e);
        }
    }

    // package-private for testing
    long countStaleRows() {
        Long count = jdbc.queryForObject("""
            SELECT COUNT(*) FROM store_products
            WHERE updated_at < now() - (? * interval '1 day')
            """, Long.class, STALE_AFTER_DAYS);
        return count == null ? 0 : count;
    }
}