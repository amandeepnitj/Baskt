package com.avee.baskt.auth;

import com.avee.baskt.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends AbstractIntegrationTest {

    @Test
    void register_thenDuplicate_returns201Then409() throws Exception {
        String email = uniqueEmail();

        registerRaw(email, "password123", "CUSTOMER").andExpect(status().isCreated());
        registerRaw(email, "password123", "CUSTOMER").andExpect(status().isConflict());
    }

    @Test
    void register_invalidEmail_returns400() throws Exception {
        registerRaw("not-an-email", "password123", "CUSTOMER").andExpect(status().isBadRequest());
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        registerRaw(uniqueEmail(), "short", "CUSTOMER").andExpect(status().isBadRequest());
    }

    @Test
    void register_adminRole_returns400() throws Exception {
        registerRaw(uniqueEmail(), "password123", "ADMIN").andExpect(status().isBadRequest());
    }

    @Test
    void login_validCredentials_returnsToken() throws Exception {
        String email = uniqueEmail();
        registerRaw(email, "password123", "STORE_OWNER").andExpect(status().isCreated());

        assertThat(loginToken(email, "password123")).isNotBlank();
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        registerRaw(email, "password123", "CUSTOMER").andExpect(status().isCreated());

        loginRaw(email, "wrong-password").andExpect(status().isUnauthorized());
    }

    @Test
    void login_unknownEmail_returns401() throws Exception {
        loginRaw(uniqueEmail(), "password123").andExpect(status().isUnauthorized());
    }

    @Test
    void password_isStoredHashed() throws Exception {
        String email = uniqueEmail();
        registerRaw(email, "password123", "CUSTOMER").andExpect(status().isCreated());

        String stored = jdbc.queryForObject(
                "SELECT password_hash FROM users WHERE email = ?", String.class, email);

        assertThat(stored).startsWith("$2").isNotEqualTo("password123");
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/stores/mine"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withGarbageToken_returns401() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/stores/mine")
                        .header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }
}