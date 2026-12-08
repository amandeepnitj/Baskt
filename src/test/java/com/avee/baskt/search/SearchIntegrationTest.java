package com.avee.baskt.search;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class SearchIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    // Toronto-ish coords for deterministic distance checks
    private static final double LAT = 43.65;
    private static final double LNG = -79.38;

    /** Creates a verified store that stocks one product at the given coords. */
    private long verifiedStoreWithProduct(String tag, double lat, double lng, String productName) throws Exception {
        String admin = adminToken();

        // product
        String pBody = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + productName + "\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andReturn().getResponse().getContentAsString();
        long productId = Long.parseLong(pBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // store owned by a fresh owner
        String owner = tokenFor("STORE_OWNER");
        String sBody = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Store " + tag + "\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":" + lat + ",\"longitude\":" + lng + "}"))
                .andReturn().getResponse().getContentAsString();
        long storeId = Long.parseLong(sBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // verify
        mockMvc.perform(patch("/api/admin/stores/" + storeId + "/verify")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());

        // stock it (no version = first insert)
        mockMvc.perform(put("/api/stores/" + storeId + "/inventory/" + productId)
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":3.99,\"inStock\":true}"))
                .andExpect(status().isOk());

        return storeId;
    }

    @Test
    void findsVerifiedStoreWithinRadius() throws Exception {
        long storeId = verifiedStoreWithProduct("near", LAT, LNG, "Amul Butter " + System.nanoTime());

        // product name includes a unique suffix; search by the unique tag
        // (extract it or just search by "Amul Butter")
        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .param("q", "Amul Butter")
                        .param("lat", String.valueOf(LAT))
                        .param("lng", String.valueOf(LNG))
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].storeId").value(storeId))
                .andExpect(jsonPath("$.content[0].distanceKm").isNumber())
                .andExpect(jsonPath("$.content[0].stale").value(false));
    }

    @Test
    void excludesStoresOutsideRadius() throws Exception {
        // store ~100km away
        verifiedStoreWithProduct("far", LAT + 1.0, LNG, "FarProduct " + System.nanoTime());

        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .param("q", "FarProduct")
                        .param("lat", String.valueOf(LAT))
                        .param("lng", String.valueOf(LNG))
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void unverifiedStoreIsExcluded() throws Exception {
        // Create an UNVERIFIED store via the owner path (no verify call)
        String admin = adminToken();
        String pBody = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"UnverifiedItem\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andReturn().getResponse().getContentAsString();
        long productId = Long.parseLong(pBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        String owner = tokenFor("STORE_OWNER");
        String sBody = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Unverified Store\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":" + LAT + ",\"longitude\":" + LNG + "}"))
                .andReturn().getResponse().getContentAsString();
        long storeId = Long.parseLong(sBody.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(put("/api/stores/" + storeId + "/inventory/" + productId)
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":1.00,\"inStock\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .param("q", "UnverifiedItem")
                        .param("lat", String.valueOf(LAT))
                        .param("lng", String.valueOf(LNG))
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void missingQReturns400() throws Exception {
        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .param("lat", String.valueOf(LAT))
                        .param("lng", String.valueOf(LNG)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void radiusTooLargeReturns400() throws Exception {
        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER"))
                        .param("q", "milk")
                        .param("lat", String.valueOf(LAT))
                        .param("lng", String.valueOf(LNG))
                        .param("radiusKm", "999"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anonymousReturns401() throws Exception {
        mockMvc.perform(get("/api/search")
                        .param("q", "milk")
                        .param("lat", String.valueOf(LAT))
                        .param("lng", String.valueOf(LNG)))
                .andExpect(status().isUnauthorized());
    }
}