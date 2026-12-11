package com.avee.baskt.notification;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.Optional;

@Repository
public class InquiryRepository {

    private final JdbcTemplate jdbc;

    public InquiryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long create(long customerId, long storeId, String items, String idempotencyKey) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                INSERT INTO inquiries (customer_id, store_id, items, idempotency_key)
                VALUES (?, ?, ?, ?)
                """, new String[]{"id"});
            ps.setLong(1, customerId);
            ps.setLong(2, storeId);
            ps.setString(3, items);
            ps.setString(4, idempotencyKey);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    public Optional<Inquiry> findById(long id) {
        return jdbc.query("""
            SELECT id, customer_id, store_id, items, status, idempotency_key, notified_at, created_at
            FROM inquiries WHERE id = ?
            """,
                (rs, n) -> new Inquiry(
                        rs.getLong("id"), rs.getLong("customer_id"), rs.getLong("store_id"),
                        rs.getString("items"), rs.getString("status"), rs.getString("idempotency_key"),
                        rs.getObject("notified_at", java.time.OffsetDateTime.class),
                        rs.getObject("created_at", java.time.OffsetDateTime.class)),
                id).stream().findFirst();
    }

    public Optional<Inquiry> findByIdempotencyKey(String key) {
        return jdbc.query("SELECT id FROM inquiries WHERE idempotency_key = ?",
                        (rs, n) -> rs.getLong("id"), key).stream().findFirst()
                .flatMap(this::findById);
    }

    public void markNotified(long id) {
        jdbc.update("UPDATE inquiries SET status = 'NOTIFIED', notified_at = now() WHERE id = ?", id);
    }
}