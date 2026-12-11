package com.avee.baskt.store;

public record WhatsAppLinkResponse(
        long storeId,
        String storeName,
        String whatsappUrl
) {}