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
class ErrorHandlingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void validationReturns400AndErrorShape() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    void missingTokenReturns401AndErrorShape() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void methodLevelForbiddenReturns403AndErrorShape() throws Exception {
        // CUSTOMER hitting an ADMIN-only endpoint, denied by @PreAuthorize
        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void missingResourceReturns404AndErrorShape() throws Exception {
        mockMvc.perform(get("/api/stores/999999")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void staleVersionReturns409AndErrorShape() throws Exception {
        // reuse the inventory conflict path from Session 2 — or a simpler conflict:
        // registering a duplicate email returns 409
        String email = "dup-" + System.nanoTime() + "@test.com";
        String body = "{\"email\":\"" + email + "\",\"password\":\"password123\",\"role\":\"CUSTOMER\"}";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void swaggerUiIsPublicAndApiDocsLoad() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths").exists());
    }
}