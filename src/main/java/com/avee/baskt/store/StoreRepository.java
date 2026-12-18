package com.avee.baskt.store;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class StoreRepository {

    private static final String SELECT = """
            SELECT id, owner_id, name, phone, address, verified,
                   ST_Y(location::geometry) AS latitude,
                   ST_X(location::geometry) AS longitude
            FROM stores s
            """;

    private static final RowMapper<StoreResponse> MAPPER = (rs, i) -> new StoreResponse(
            rs.getLong("id"),
            rs.getLong("owner_id"),
            rs.getString("name"),
            rs.getString("phone"),
            rs.getString("address"),
            rs.getDouble("latitude"),
            rs.getDouble("longitude"),
            rs.getBoolean("verified"));

    private final JdbcTemplate jdbc;

    public StoreRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long create(long ownerId, StoreRequest r) {
        Long id = jdbc.queryForObject("""
                INSERT INTO stores (owner_id, name, phone, address, location)
                VALUES (?, ?, ?, ?, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography)
                RETURNING id
                """, Long.class,
                ownerId, r.name(), r.phone(), r.address(),
                r.longitude().doubleValue(), r.latitude().doubleValue());
        return id;
    }

    public Optional<StoreResponse> findById(long id) {
        return jdbc.query(SELECT + " WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    public List<StoreResponse> findByOwner(long ownerId) {
        return jdbc.query(SELECT + " WHERE owner_id = ? ORDER BY id", MAPPER, ownerId);
    }

    public int update(long id, StoreRequest r) {
        return jdbc.update("""
                UPDATE stores
                SET name = ?, phone = ?, address = ?,
                    location = ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography
                WHERE id = ?
                """,
                r.name(), r.phone(), r.address(),
                r.longitude().doubleValue(), r.latitude().doubleValue(), id);
    }

    public List<StoreResponse> findUnverified(int limit, int offset) {
        return jdbc.query(SELECT + " WHERE s.verified = false ORDER BY s.id LIMIT ? OFFSET ?",
                MAPPER, limit, offset);
    }

    public long countUnverified() {
        Long n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stores WHERE verified = false", Long.class);
        return n == null ? 0 : n;
    }

    public int markVerified(long id) {
        return jdbc.update("UPDATE stores SET verified = true WHERE id = ?", id);
    }
}