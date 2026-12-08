package com.avee.baskt.search;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SearchRepository {

    private final JdbcTemplate jdbc;

    public SearchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<SearchResult> MAPPER = (rs, n) -> new SearchResult(
            rs.getLong("store_id"),
            rs.getString("store_name"),
            rs.getString("address"),
            rs.getString("phone"),
            rs.getDouble("distance_km"),
            rs.getLong("product_id"),
            rs.getString("product_name"),
            rs.getString("brand"),
            rs.getString("unit"),
            rs.getBigDecimal("price"),
            rs.getBoolean("in_stock"),
            rs.getBoolean("stale"),
            rs.getObject("updated_at", java.time.OffsetDateTime.class)
    );

    /**
     * One query: verified stores within radius, matching the product name
     * (trigram similarity), ordered by distance. Each row is one (store, product) pair.
     */
    public List<SearchResult> search(String q, double lat, double lng, double radiusKm,
                                     long staleAfterMinutes, int limit, int offset) {
        String sql = """
            WITH origin AS (
                SELECT ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography AS pt
            )
            SELECT
                s.id                  AS store_id,
                s.name                AS store_name,
                s.address             AS address,
                s.phone               AS phone,
                ST_Distance(s.location, o.pt) / 1000.0 AS distance_km,
                p.id                  AS product_id,
                p.name                AS product_name,
                p.brand               AS brand,
                p.unit                AS unit,
                sp.price              AS price,
                sp.in_stock           AS in_stock,
                (sp.updated_at < now() - (? * interval '1 minute')) AS stale,
                sp.updated_at         AS updated_at
            FROM stores s
            CROSS JOIN origin o
            JOIN store_products sp ON sp.store_id = s.id
            JOIN products p        ON p.id = sp.product_id
            WHERE s.verified = true
              AND ST_DWithin(s.location, o.pt, ? * 1000.0)
              AND (p.name % ? OR p.name ILIKE '%' || ? || '%')
            ORDER BY distance_km ASC, p.name ASC, p.id ASC
            LIMIT ? OFFSET ?
            """;
        return jdbc.query(sql, MAPPER,
                lng, lat,                       // ST_MakePoint(longitude, latitude) — lng first!
                staleAfterMinutes,
                radiusKm,
                q, q,                           // trigram % and ILIKE fallback
                limit, offset);
    }

    public long count(String q, double lat, double lng, double radiusKm) {
        String sql = """
            WITH origin AS (
                SELECT ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography AS pt
            )
            SELECT COUNT(*)
            FROM stores s
            CROSS JOIN origin o
            JOIN store_products sp ON sp.store_id = s.id
            JOIN products p        ON p.id = sp.product_id
            WHERE s.verified = true
              AND ST_DWithin(s.location, o.pt, ? * 1000.0)
              AND (p.name % ? OR p.name ILIKE '%' || ? || '%')
            """;
        Long n = jdbc.queryForObject(sql, Long.class, lng, lat, radiusKm, q, q);
        return n == null ? 0 : n;
    }
}