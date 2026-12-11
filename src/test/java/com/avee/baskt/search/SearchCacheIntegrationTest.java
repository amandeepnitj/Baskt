package com.avee.baskt.search;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
//import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class SearchCacheIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mockMvc;
    @MockitoSpyBean SearchRepository searchRepository;

    @Test
    void secondIdenticalSearchHitsCache() throws Exception {
        String token = tokenFor("CUSTOMER");
        String q = "cache-test-" + System.nanoTime();
        String lat = "43.65", lng = "-79.38";

        // First call — cache miss, repository runs
        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + token)
                        .param("q", q).param("lat", lat).param("lng", lng).param("radiusKm", "5"))
                .andExpect(status().isOk());

        // Second call — same rounded coords, same query → cache hit
        mockMvc.perform(get("/api/search")
                        .header("Authorization", "Bearer " + token)
                        .param("q", q).param("lat", lat).param("lng", lng).param("radiusKm", "5"))
                .andExpect(status().isOk());

        // Repository.search should have been called exactly once
        verify(searchRepository, times(1)).search(any(), anyDouble(), anyDouble(), anyDouble(), anyLong(), anyInt(), anyInt());
    }
}