package com.avee.baskt.inventory.upload;

import java.time.OffsetDateTime;

public record UploadJob(
        long id, long storeId, long uploaderId, String status,
        int totalRows, int successRows, int errorRows, String errorReport,
        OffsetDateTime createdAt
) {}