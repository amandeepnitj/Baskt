package com.avee.baskt.inventory;

import com.avee.baskt.inventory.upload.CsvRow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.*;

@Repository
public class InventoryRepository {

    private final JdbcTemplate jdbc;
    // field
    private final NamedParameterJdbcTemplate namedJdbc;

    public InventoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    private static final RowMapper<InventoryResponse> MAPPER = (rs, n) -> new InventoryResponse(
            rs.getLong("product_id"),
            rs.getString("name"),
            rs.getString("brand"),
            rs.getString("unit"),
            rs.getBigDecimal("price"),
            rs.getBoolean("in_stock"),
            rs.getObject("updated_at", java.time.OffsetDateTime.class),
            rs.getLong("version")
    );

    /** Returns 0 rows affected if another change won, or if the row doesn't exist. */
    public int updateWithVersion(Long storeId, Long productId, BigDecimal price,
                                 boolean inStock, long expectedVersion) {
        return jdbc.update("""
            UPDATE store_products
            SET price = ?, in_stock = ?, updated_at = now(), version = version + 1
            WHERE store_id = ? AND product_id = ? AND version = ?
            """, price, inStock, storeId, productId, expectedVersion);
    }

    /** First-time add; safe if two requests race. */
    public void insertIfAbsent(Long storeId, Long productId, BigDecimal price, boolean inStock) {
        jdbc.update("""
            INSERT INTO store_products (store_id, product_id, price, in_stock)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (store_id, product_id) DO NOTHING
            """, storeId, productId, price, inStock);
    }

    public Optional<InventoryResponse> findOne(Long storeId, Long productId) {
        List<InventoryResponse> rows = jdbc.query("""
            SELECT sp.product_id, p.name, p.brand, p.unit, sp.price, sp.in_stock, sp.updated_at, sp.version
            FROM store_products sp
            JOIN products p ON p.id = sp.product_id
            WHERE sp.store_id = ? AND sp.product_id = ?
            """, MAPPER, storeId, productId);
        return rows.stream().findFirst();
    }

    public List<InventoryResponse> findPage(Long storeId, int limit, int offset) {
        return jdbc.query("""
            SELECT sp.product_id, p.name, p.brand, p.unit, sp.price, sp.in_stock, sp.updated_at, sp.version
            FROM store_products sp
            JOIN products p ON p.id = sp.product_id
            WHERE sp.store_id = ?
            ORDER BY p.name ASC, sp.product_id ASC
            LIMIT ? OFFSET ?
            """, MAPPER, storeId, limit, offset);
    }

    public long countByStore(Long storeId) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM store_products WHERE store_id = ?", Long.class, storeId);
        return count == null ? 0 : count;
    }

    public boolean exists(Long storeId, Long productId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM store_products WHERE store_id = ? AND product_id = ?",
                Integer.class, storeId, productId);
        return n != null && n > 0;
    }
    // add to InventoryRepository
    public void upsertBulk(Long storeId, List<CsvRow> rows) {
        jdbc.batchUpdate("""
        INSERT INTO store_products (store_id, product_id, price, in_stock)
        VALUES (?, ?, ?, ?)
        ON CONFLICT (store_id, product_id)
        DO UPDATE SET price = EXCLUDED.price,
                      in_stock = EXCLUDED.in_stock,
                      updated_at = now(),
                      version = store_products.version + 1
        """,
                rows.stream().map(r -> new Object[]{storeId, r.productId(), r.price(), r.inStock()}).toList());
    }


// constructor add: this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);

    public Set<Long> findExistingProductIds(Set<Long> ids) {
        if (ids.isEmpty()) return Set.of();
        List<Long> found = namedJdbc.queryForList(
                "SELECT id FROM products WHERE id IN (:ids)",
                Map.of("ids", ids), Long.class);
        return new HashSet<>(found);
    }

}