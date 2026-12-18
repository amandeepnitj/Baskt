package com.avee.baskt.store;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StoreIntegrationTest extends AbstractIntegrationTest {

    private static final String STORE_JSON = """
            {"name":"Sharma Kirana","phone":"+91 98765 43210",
             "address":"12 Market Road","latitude":28.6139,"longitude":77.2090}""";

    private long createStore(String token) throws Exception {
        String location = mvc.perform(post("/api/stores")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(STORE_JSON))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void create_withoutToken_returns401() throws Exception {
        mvc.perform(post("/api/stores").contentType(MediaType.APPLICATION_JSON).content(STORE_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_asCustomer_returns403() throws Exception {
        String customer = tokenFor("CUSTOMER");

        mvc.perform(post("/api/stores").header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(STORE_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_asOwner_returns201_unverified_withLocationHeader() throws Exception {
        String owner = tokenFor("STORE_OWNER");

        String body = mvc.perform(post("/api/stores").header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(STORE_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains("\"verified\":false").contains("Sharma Kirana");
    }

    @Test
    void create_withInvalidLatitude_returns400() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        String bad = STORE_JSON.replace("28.6139", "95");

        mvc.perform(post("/api/stores").header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_withBlankName_returns400() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        String bad = STORE_JSON.replace("Sharma Kirana", "");

        mvc.perform(post("/api/stores").header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_asCustomer_returns200() throws Exception {
        long id = createStore(tokenFor("STORE_OWNER"));

        mvc.perform(get("/api/stores/" + id).header("Authorization", bearer(tokenFor("CUSTOMER"))))
                .andExpect(status().isOk());
    }

    @Test
    void mine_listsOnlyOwnStores() throws Exception {
        String owner1 = tokenFor("STORE_OWNER");
        String owner2 = tokenFor("STORE_OWNER");
        createStore(owner1);

        String mine1 = mvc.perform(get("/api/stores/mine").header("Authorization", bearer(owner1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String mine2 = mvc.perform(get("/api/stores/mine").header("Authorization", bearer(owner2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(mine1).contains("Sharma Kirana");
        assertThat(mine2).isEqualTo("[]");
    }

    @Test
    void update_byOwner_returns200() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long id = createStore(owner);

        mvc.perform(put("/api/stores/" + id).header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STORE_JSON.replace("Sharma Kirana", "Sharma Mart")))
                .andExpect(status().isOk());
    }

    @Test
    void update_byDifferentOwner_returns403() throws Exception {
        long id = createStore(tokenFor("STORE_OWNER"));
        String otherOwner = tokenFor("STORE_OWNER");

        mvc.perform(put("/api/stores/" + id).header("Authorization", bearer(otherOwner))
                        .contentType(MediaType.APPLICATION_JSON).content(STORE_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_missingStore_returns404() throws Exception {
        String owner = tokenFor("STORE_OWNER");

        mvc.perform(put("/api/stores/999999").header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(STORE_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_triesToSelfVerify_isIgnored() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long id = createStore(owner);
        String sneaky = STORE_JSON.replace("{", "{\"verified\":true,");

        mvc.perform(put("/api/stores/" + id).header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(sneaky))
                .andExpect(status().isOk());

        String body = mvc.perform(get("/api/stores/" + id).header("Authorization", bearer(owner)))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"verified\":false");
    }

    @Test
    void verify_byOwner_returns403() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long id = createStore(owner);

        mvc.perform(patch("/api/admin/stores/" + id + "/verify")
                        .header("Authorization", bearer(owner)))
                .andExpect(status().isForbidden());
    }

    @Test
    void verify_byAdmin_returns204_andStoreBecomesVerified() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long id = createStore(owner);

        mvc.perform(patch("/api/admin/stores/" + id + "/verify")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isNoContent());

        String body = mvc.perform(get("/api/stores/" + id).header("Authorization", bearer(owner)))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"verified\":true");
    }

    @Test
    void verify_missingStore_returns404() throws Exception {
        mvc.perform(patch("/api/admin/stores/999999/verify")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void location_isStoredLongitudeFirst() throws Exception {
        long id = createStore(tokenFor("STORE_OWNER"));

        String wkt = jdbc.queryForObject(
                "SELECT ST_AsText(location::geometry) FROM stores WHERE id = ?", String.class, id);

        assertThat(wkt).isEqualTo("POINT(77.209 28.6139)");
    }
    @Test
    void adminListsUnverifiedStores() throws Exception {
        // owner creates a store (unverified)
        String owner = tokenFor("STORE_OWNER");
        mvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pending Store\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":43.65,\"longitude\":-79.38}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/admin/stores")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void nonAdminCannotListUnverified() throws Exception {
        mvc.perform(get("/api/admin/stores")
                        .header("Authorization", "Bearer " + tokenFor("CUSTOMER")))
                .andExpect(status().isForbidden());
    }
}