package com.avee.baskt.notification;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class InquiryIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mockMvc;

    private long store(String ownerToken) throws Exception {
        String body = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Inq Store\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":43.65,\"longitude\":-79.38}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void customerCreatesInquiry() throws Exception {
        long storeId = store(tokenFor("STORE_OWNER"));
        String key = "inq-" + System.nanoTime();

        mockMvc.perform(post("/api/inquiries")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"storeId\":" + storeId + ",\"items\":\"2x milk\",\"idempotencyKey\":\"" + key + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.idempotencyKey").value(key));
    }

    @Test
    void duplicateIdempotencyKeyReturns409() throws Exception {
        long storeId = store(tokenFor("STORE_OWNER"));
        String key = "dup-" + System.nanoTime();
        String body = "{\"storeId\":" + storeId + ",\"items\":\"1x bread\",\"idempotencyKey\":\"" + key + "\"}";

        mockMvc.perform(post("/api/inquiries")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/inquiries")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void missingItemsReturns400() throws Exception {
        long storeId = store(tokenFor("STORE_OWNER"));
        mockMvc.perform(post("/api/inquiries")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"storeId\":" + storeId + ",\"idempotencyKey\":\"x-" + System.nanoTime() + "\"}"))
                .andExpect(status().isBadRequest());
    }
}