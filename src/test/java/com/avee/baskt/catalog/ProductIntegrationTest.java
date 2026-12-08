package com.avee.baskt.catalog;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class ProductIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void adminCanCreateAndListProducts() throws Exception {
        String admin = adminToken();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"Amul Butter","brand":"Amul","category":"Dairy","unit":"500g"}
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Amul Butter"));

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .param("q", "butter")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Amul Butter"))
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void customerCannotCreateProduct() throws Exception {
        String customer = tokenFor("CUSTOMER");
        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"Milk","brand":"X","category":"Dairy","unit":"1L"}
                            """))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotList() throws Exception {
        mockMvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void blankNameIsRejected() throws Exception {
        String admin = adminToken();
        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"","category":"Dairy"}
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sizeIsCappedAtFifty() throws Exception {
        String admin = adminToken();
        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .param("size", "5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));
    }
}