package com.avee.baskt.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 100) String brand,
        @Size(max = 100) String category,
        @Size(max = 30) String unit
) {}