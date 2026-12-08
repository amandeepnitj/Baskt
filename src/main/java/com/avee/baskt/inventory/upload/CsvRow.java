package com.avee.baskt.inventory.upload;

import java.math.BigDecimal;

/** One parsed data row. `lineNumber` is the file line (header = line 1). */
public record CsvRow(
        int lineNumber,
        long productId,
        BigDecimal price,
        boolean inStock
) {}