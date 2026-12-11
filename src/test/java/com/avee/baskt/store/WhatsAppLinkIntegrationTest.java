package com.avee.baskt.store;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class WhatsAppLinkIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    private long storeWithPhone(String ownerToken, String phone) throws Exception {
        var result = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"WA Store\",\"phone\":\"" + phone + "\"," +
                                "\"address\":\"1 Test St\",\"latitude\":43.65,\"longitude\":-79.38}"))
                .andExpect(status().isCreated())   // <-- fail here, not in parseLong
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(result.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void customerGetsWaMeUrlForStore() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        // +1 555 123 4567 — allowed by ^[+0-9][0-9 -]{7,18}$
        long storeId = storeWithPhone(owner, "+1 555 123 4567");

        mockMvc.perform(get("/api/stores/" + storeId + "/whatsapp-link")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeId").value(storeId))
                .andExpect(jsonPath("$.storeName").value("WA Store"))
                .andExpect(jsonPath("$.whatsappUrl").value(
                        org.hamcrest.Matchers.startsWith("https://wa.me/15551234567?text=")))
                .andExpect(jsonPath("$.whatsappUrl").value(
                        org.hamcrest.Matchers.containsString("Baskt")));
    }

    @Test
    void missingStoreReturns404() throws Exception {
        mockMvc.perform(get("/api/stores/9999999/whatsapp-link")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void anonymousReturns401() throws Exception {
        mockMvc.perform(get("/api/stores/1/whatsapp-link"))
                .andExpect(status().isUnauthorized());
    }
}