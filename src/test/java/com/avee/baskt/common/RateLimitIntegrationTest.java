package com.avee.baskt.common;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class RateLimitIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void loginIsRateLimitedAfterTenAttempts() throws Exception {
        // Unique IP per test run so the bucket starts fresh
        String testIp = "10." + ((System.nanoTime() >> 16) & 0xFF) + "."
                + ((System.nanoTime() >> 8) & 0xFF) + "." + (System.nanoTime() & 0xFF);

        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", testIp)  // isolate the bucket
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nobody@test.com\",\"password\":\"wrong\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", testIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@test.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void searchIsRateLimitedPerUser() throws Exception {
        String token = tokenFor("CUSTOMER");
        String q = "ratelimit-" + System.nanoTime();

        // 30 allowed
        for (int i = 0; i < 30; i++) {
            mockMvc.perform(get("/api/search")
                            .header("Authorization", "Bearer " + token)
                            .header("X-Forwarded-For", uniqueTestIp())
                            .param("q", q).param("lat", "43.65").param("lng", "-79.38").param("radiusKm", "5"))
                    .andExpect(status().isOk());
        }

        // 31st → 429
        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", uniqueTestIp())
                        .param("q", q).param("lat", "43.65").param("lng", "-79.38").param("radiusKm", "5"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}