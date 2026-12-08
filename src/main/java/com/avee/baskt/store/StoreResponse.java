package com.avee.baskt.store;

public record StoreResponse(
        long id,
        long ownerId,
        String name,
        String phone,
        String address,
        double latitude,
        double longitude,
        boolean verified) {
}