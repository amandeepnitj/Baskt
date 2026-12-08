package com.avee.baskt.inventory;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class InventoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    // Helper: create a product as admin, then a store as an owner, returning ids.
    // Adapt to your existing test helpers. If AbstractIntegrationTest already has
    // createProduct(...) / createStore(...), use those instead.
    private record Fixture(long storeId, long productId, String ownerToken) {}

    private Fixture newStoreAndProduct(String unique) throws Exception {
        String admin = adminToken();
        String owner = tokenFor("STORE_OWNER");

        String productBody = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Item " + unique + "\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andReturn().getResponse().getContentAsString();
        long productId = Long.parseLong(productBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        String storeBody = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Store " + unique + "\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":43.65,\"longitude\":-79.38}"))
                .andReturn().getResponse().getContentAsString();
        long storeId = Long.parseLong(storeBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        return new Fixture(storeId, productId, owner);
    }

    @Test
    void ownerCanAddThenUpdateWithVersion() throws Exception {
        Fixture f = newStoreAndProduct("A");

        // First add: version omitted
        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + f.ownerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":4.99,\"inStock\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(4.99))
                .andExpect(jsonPath("$.version").value(0));

        // Update with the version we read
        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + f.ownerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":5.49,\"inStock\":false,\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(5.49))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void staleVersionReturnsConflict() throws Exception {
        Fixture f = newStoreAndProduct("B");

        // insert -> version 0
        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + f.ownerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":1.00,\"inStock\":true}"))
                .andExpect(status().isOk());

        // first update with version 0 -> succeeds, version becomes 1
        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + f.ownerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":2.00,\"inStock\":true,\"version\":0}"))
                .andExpect(status().isOk());

        // second update with the stale version 0 -> 409
        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + f.ownerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":3.00,\"inStock\":true,\"version\":0}"))
                .andExpect(status().isConflict());
    }

    @Test
    void nonOwnerCannotUpdate() throws Exception {
        Fixture f = newStoreAndProduct("C");
        String otherOwner = tokenFor("STORE_OWNER"); // a different user

        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + otherOwner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":1.00,\"inStock\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void negativePriceIsRejected() throws Exception {
        Fixture f = newStoreAndProduct("D");

        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + f.ownerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":-1.00,\"inStock\":true}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerCannotUpdate() throws Exception {
        Fixture f = newStoreAndProduct("E");
        String customer = tokenFor("CUSTOMER");

        mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + f.productId())
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":1.00,\"inStock\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerCanListOwnInventoryPaginated() throws Exception {
        Fixture f = newStoreAndProduct("F");
        String owner = f.ownerToken();

        // First product comes from the fixture; add two more and stock all three.
        long p1 = f.productId();
        long p2 = createProduct("F2");
        long p3 = createProduct("F3");

        for (long pid : new long[]{p1, p2, p3}) {
            mockMvc.perform(put("/api/stores/" + f.storeId() + "/inventory/" + pid)
                            .header("Authorization", "Bearer " + owner)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"price\":1.00,\"inStock\":true}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/stores/" + f.storeId() + "/inventory")
                        .header("Authorization", "Bearer " + owner)
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    private long createProduct(String name) throws Exception {
        String body = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }
}