package com.avee.baskt.search;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SearchResult(
        long storeId,
        String storeName,
        String address,
        String phone,
        double distanceKm,
        long productId,
        String productName,
        String brand,
        String unit,
        BigDecimal price,
        boolean inStock,
        boolean stale,               // updated_at older than threshold
        OffsetDateTime updatedAt
) {}
