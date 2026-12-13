package com.avee.baskt;


import org.junit.jupiter.api.BeforeEach;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.containers.GenericContainer;
import java.util.Set;

import org.testcontainers.utility.DockerImageName;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// add the @AutoConfigureMockMvc import with Alt+Enter
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> DB = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4")
                    .asCompatibleSubstituteFor("postgres"));

    static {
        DB.start();
    }
    private static final GenericContainer<?> REDIS_CONTAINER =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                    .withExposedPorts(6379);

    static {
        REDIS_CONTAINER.start();
    }

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS_CONTAINER::getHost);
        registry.add("spring.data.redis.port", REDIS_CONTAINER::getFirstMappedPort);
    }

    protected static final String ADMIN_EMAIL = "admin@test.com";
    protected static final String ADMIN_PASSWORD = "admin-password-123";

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
        r.add("app.admin.email", () -> ADMIN_EMAIL);
        r.add("app.admin.password", () -> ADMIN_PASSWORD);
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired private StringRedisTemplate redisTemplate;


    protected static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@test.com";
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected ResultActions registerRaw(String email, String password, String role) throws Exception {
        String body = "{\"email\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}"
                .formatted(email, password, role);
        return mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions loginRaw(String email, String password) throws Exception {
        String body = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected String loginToken(String email, String password) throws Exception {
        String body = loginRaw(email, password).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return body.split("\"")[3];   // {"token":"abc"} -> abc
    }

    /** Registers a brand-new user with the given role and returns a valid token. */
    protected String tokenFor(String role) throws Exception {
        String email = uniqueEmail();
        registerRaw(email, "password123", role).andExpect(status().isCreated());
        return loginToken(email, "password123");
    }

    protected String adminToken() throws Exception {
        return loginToken(ADMIN_EMAIL, ADMIN_PASSWORD);
    }
    @BeforeEach
    void clearRateLimitKeys() {
        Set<String> keys = redisTemplate.keys("rl:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
    // In AbstractIntegrationTest
    protected static String uniqueTestIp() {
        long nano = System.nanoTime();
        return "10." + ((nano >> 16) & 0xFF) + "." + ((nano >> 8) & 0xFF) + "." + (nano & 0xFF);
    }
    //from reddismq
    private static final GenericContainer<?> RABBIT =
            new GenericContainer<>(DockerImageName.parse("rabbitmq:4-management"))
                    .withExposedPorts(5672);

    static { RABBIT.start(); }

    @DynamicPropertySource
    static void rabbitProps(DynamicPropertyRegistry r) {
        r.add("spring.rabbitmq.host", RABBIT::getHost);
        r.add("spring.rabbitmq.port", RABBIT::getFirstMappedPort);
    }
}
