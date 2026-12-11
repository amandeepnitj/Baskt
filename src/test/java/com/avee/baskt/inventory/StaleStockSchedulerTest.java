package com.avee.baskt.inventory;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class StaleStockSchedulerTest extends AbstractIntegrationTest {

    @Autowired StaleStockScheduler scheduler;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mockMvc;

    @Test
    void countsStaleRows() throws Exception {
        // 1. Create a product as admin
        String pBody = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"StaleTest " + System.nanoTime() + "\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long productId = Long.parseLong(pBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // 2. Create a store as a store owner
        String owner = tokenFor("STORE_OWNER");
        String sBody = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Stale Store " + System.nanoTime() + "\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":43.65,\"longitude\":-79.38}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long storeId = Long.parseLong(sBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // 3. Insert the store_products row with an old updated_at
        jdbc.update("""
            INSERT INTO store_products (store_id, product_id, price, in_stock, updated_at)
            VALUES (?, ?, 4.99, true, now() - interval '10 days')
            """, storeId, productId);

        // 4. Assert the scheduler counts it
        assertThat(scheduler.countStaleRows()).isGreaterThanOrEqualTo(1);
    }
}