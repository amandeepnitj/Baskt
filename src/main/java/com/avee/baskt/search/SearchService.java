package com.avee.baskt.search;

import com.avee.baskt.common.BadRequestException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SearchService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_RADIUS_KM = 50;
    private static final long STALE_AFTER_MINUTES = 7 * 24 * 60; // 7 days

    private final SearchRepository searchRepository;

    public SearchService(SearchRepository searchRepository) {
        this.searchRepository = searchRepository;
    }

    @Cacheable(
            cacheNames = "search",
            key = "#q + ':' + T(java.lang.Math).round(#lat * 1000) + ':' " +
                    "+ T(java.lang.Math).round(#lng * 1000) + ':' + #radiusKm + ':' + #page + ':' + #size"
    )
    @Transactional(readOnly = true)
    public SearchResponse search(String q, Double lat, Double lng, Double radiusKm, int page, int size) {
        if (q == null || q.isBlank()) throw new BadRequestException("Query parameter 'q' is required");
        if (lat == null || lng == null) throw new BadRequestException("Parameters 'lat' and 'lng' are required");
        if (lat < -90 || lat > 90) throw new BadRequestException("'lat' must be between -90 and 90");
        if (lng < -180 || lng > 180) throw new BadRequestException("'lng' must be between -180 and 180");

        double radius = radiusKm == null ? 5.0 : radiusKm;
        if (radius <= 0 || radius > MAX_RADIUS_KM) {
            throw new BadRequestException("'radiusKm' must be between 0 and " + MAX_RADIUS_KM);
        }

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);

        List<SearchResult> content = searchRepository.search(
                q.trim(), lat, lng, radius, STALE_AFTER_MINUTES, safeSize, safePage * safeSize);
        long total = searchRepository.count(q.trim(), lat, lng, radius);
        int totalPages = (int) Math.ceil((double) total / safeSize);

        return new SearchResponse(q.trim(), lat, lng, radius, safePage, safeSize, total, totalPages, content);
    }
}