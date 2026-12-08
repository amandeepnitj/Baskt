package com.avee.baskt.inventory;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record InventoryRequest(
        @NotNull @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @NotNull Boolean inStock,
        // null = first-time insert; otherwise the version the client last read
        Long version
) {}