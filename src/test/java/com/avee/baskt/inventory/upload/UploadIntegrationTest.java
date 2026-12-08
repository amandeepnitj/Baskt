package com.avee.baskt.inventory.upload;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class UploadIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    private long productId(String name) throws Exception {
        String body = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"category\":\"Test\",\"unit\":\"1kg\"}"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private long storeId(String ownerToken, String name) throws Exception {
        String body = mockMvc.perform(post("/api/stores")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"phone\":\"1234567890\"," +
                                "\"address\":\"1 Test St\",\"latitude\":43.65,\"longitude\":-79.38}"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void ownerUploadsValidCsv() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long store = storeId(owner, "Upload Store " + System.nanoTime());
        long p1 = productId("UP1 " + System.nanoTime());
        long p2 = productId("UP2 " + System.nanoTime());

        String csv = "productId,price,inStock\n" + p1 + ",4.99,true\n" + p2 + ",10.00,false\n";
        MockMultipartFile file = new MockMultipartFile("file", "inv.csv", "text/csv", csv.getBytes());

        mockMvc.perform(multipart("/api/stores/" + store + "/inventory/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalRows").value(2))
                .andExpect(jsonPath("$.successRows").value(2))
                .andExpect(jsonPath("$.errorRows").value(0));

        // confirm rows are in inventory
        mockMvc.perform(get("/api/stores/" + store + "/inventory")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void unknownProductIdFailsWholeFile() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long store = storeId(owner, "Upload Store B " + System.nanoTime());
        long p1 = productId("UPB1 " + System.nanoTime());

        String csv = "productId,price,inStock\n" + p1 + ",4.99,true\n9999999,1.00,true\n";
        MockMultipartFile file = new MockMultipartFile("file", "inv.csv", "text/csv", csv.getBytes());

        mockMvc.perform(multipart("/api/stores/" + store + "/inventory/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isBadRequest());

        // nothing written
        mockMvc.perform(get("/api/stores/" + store + "/inventory")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void nonOwnerCannotUpload() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long store = storeId(owner, "Upload Store C " + System.nanoTime());
        String other = tokenFor("STORE_OWNER");
        long p1 = productId("UPC " + System.nanoTime());

        String csv = "productId,price,inStock\n" + p1 + ",1.00,true\n";
        MockMultipartFile file = new MockMultipartFile("file", "inv.csv", "text/csv", csv.getBytes());

        mockMvc.perform(multipart("/api/stores/" + store + "/inventory/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + other))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotUpload() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long store = storeId(owner, "Upload Store D " + System.nanoTime());
        String customer = tokenFor("CUSTOMER");

        MockMultipartFile file = new MockMultipartFile("file", "inv.csv", "text/csv",
                "productId,price,inStock\n1,1.00,true\n".getBytes());

        mockMvc.perform(multipart("/api/stores/" + store + "/inventory/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());
    }

    @Test
    void badHeaderReturns400() throws Exception {
        String owner = tokenFor("STORE_OWNER");
        long store = storeId(owner, "Upload Store E " + System.nanoTime());

        MockMultipartFile file = new MockMultipartFile("file", "inv.csv", "text/csv",
                "id,cost,stock\n1,1.00,true\n".getBytes());

        mockMvc.perform(multipart("/api/stores/" + store + "/inventory/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
    }
}