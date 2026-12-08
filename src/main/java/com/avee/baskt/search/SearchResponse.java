package com.avee.baskt.search;

import java.util.List;

public record SearchResponse(
        String query,
        double latitude,
        double longitude,
        double radiusKm,
        int page,
        int size,
        long totalElements,
        int totalPages,
        List<SearchResult> content
) {}