package com.avee.baskt.catalog;

public record ProductResponse(
        Long id,
        String name,
        String brand,
        String category,
        String unit
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getBrand(), p.getCategory(), p.getUnit());
    }
}