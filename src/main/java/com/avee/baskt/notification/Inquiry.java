package com.avee.baskt.notification;

import java.time.OffsetDateTime;

public record Inquiry(
        long id, long customerId, long storeId, String items, String status,
        String idempotencyKey, OffsetDateTime notifiedAt, OffsetDateTime createdAt
) {}