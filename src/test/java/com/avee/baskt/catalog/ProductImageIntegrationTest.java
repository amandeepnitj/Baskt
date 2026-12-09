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
class ProductImageIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    private long product(String name) throws Exception {
        String body = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void adminGetsPresignedUrl() throws Exception {
        long id = product("Img " + System.nanoTime());
        mockMvc.perform(post("/api/products/" + id + "/image-url")
                        .header("Authorization", "Bearer " + adminToken())
                        .param("contentType", "image/png"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.uploadUrl").isString())
                .andExpect(jsonPath("$.uploadUrl").value(org.hamcrest.Matchers.containsString("X-Amz-Signature")))
                .andExpect(jsonPath("$.imageKey").value(org.hamcrest.Matchers.startsWith("products/" + id + "/")))
                .andExpect(jsonPath("$.expiresInSeconds").value(300));
    }

    @Test
    void rejectsUnsupportedContentType() throws Exception {
        long id = product("ImgBad " + System.nanoTime());
        mockMvc.perform(post("/api/products/" + id + "/image-url")
                        .header("Authorization", "Bearer " + adminToken())
                        .param("contentType", "application/pdf"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void unknownProductReturns404() throws Exception {
        mockMvc.perform(post("/api/products/9999999/image-url")
                        .header("Authorization", "Bearer " + adminToken())
                        .param("contentType", "image/png"))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonAdminCannotGetUrl() throws Exception {
        long id = product("ImgAuth " + System.nanoTime());
        mockMvc.perform(post("/api/products/" + id + "/image-url")
                        .header("Authorization", "Bearer " + tokenFor("STORE_OWNER"))
                        .param("contentType", "image/png"))
                .andExpect(status().isForbidden());
    }

    @Test
    void attachSavesImageKeyOnProduct() throws Exception {
        long id = product("ImgAttach " + System.nanoTime());
        mockMvc.perform(patch("/api/products/" + id + "/image")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"imageKey\":\"products/" + id + "/abc.png\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageKey").value("products/" + id + "/abc.png"));

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + adminToken())
                        .param("q", "ImgAttach"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].imageKey").value("products/" + id + "/abc.png"));
    }
}