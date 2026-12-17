package com.avee.baskt.common;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final ProxyManager<byte[]> proxyManager;

    public RateLimitFilter(ProxyManager<byte[]> proxyManager) {
        this.proxyManager = proxyManager;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        log.info("RateLimitFilter: path={}, ip={}", request.getRequestURI(), request.getRemoteAddr());

        String path = request.getRequestURI();
        BucketConfiguration config;
        String key;

        if (path.equals("/api/auth/login")) {
            config = BucketConfiguration.builder()
                    .addLimit(Bandwidth.builder().capacity(10).refillGreedy(10, Duration.ofMinutes(1)).build())
                    .build();
            key = "rl:login:ip:" + clientIp(request);
        } else if (path.equals("/api/search")) {
            config = BucketConfiguration.builder()
                    .addLimit(Bandwidth.builder().capacity(30).refillGreedy(30, Duration.ofMinutes(1)).build())
                    .build();
            key = "rl:search:user:" + SecurityContextHolder.getContext().getAuthentication().getName();
        } else {
            chain.doFilter(request, response);
            return;
        }

        // ---- try/catch wraps ONLY the bucket consumption ----
        try {
            log.info("About to consume bucket for key {}", key);
            ConsumptionProbe probe = proxyManager.builder()
                    .build(key.getBytes(StandardCharsets.UTF_8), () -> config)
                    .tryConsumeAndReturnRemaining(1);

            if (probe.isConsumed()) {
                response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
                chain.doFilter(request, response);
            } else {
                long retryAfterSeconds = probe.getNanosToWaitForRefill() / 1_000_000_000 + 1;
                response.setStatus(429);
                response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
                response.setHeader("X-RateLimit-Remaining", "0");
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\":\"Too many requests. Retry after " + retryAfterSeconds + " seconds\"}");
            }
        } catch (Exception e) {
            // Fail-open: if Redis/rate-limiter is unavailable, don't block the request.
            log.error("Rate limit check failed for key {}", key, e);
            chain.doFilter(request, response);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}