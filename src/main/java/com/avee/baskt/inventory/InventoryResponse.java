package com.avee.baskt.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InventoryResponse(
        Long productId,
        String productName,
        String brand,
        String unit,
        BigDecimal price,
        boolean inStock,
        OffsetDateTime updatedAt,
        long version
) {}