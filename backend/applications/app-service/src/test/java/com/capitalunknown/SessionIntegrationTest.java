package com.capitalunknown;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import java.sql.DriverManager;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(classes = MainApplication.class)
class SessionIntegrationTest {
    private static final String SECRET = UUID.randomUUID().toString();
    private static final String APP = UUID.randomUUID().toString();
    private static final String COOKIE = "__Host-CUSESSION";
    private static final String CSRF = "X-CSRF-TOKEN";
    private static final String API = "/api/v1";
    private static final PostgreSQLContainer DB = new PostgreSQLContainer(
            "postgres@sha256:84962f84a57fd2e6333de040999ad81cb6497e10bbf428579955fec06c5db325")
            .withDatabaseName("capital_unknown").withUsername("postgres").withPassword(UUID.randomUUID().toString())
            .withEnv("MIGRATION_PASSWORD", SECRET).withEnv("APP_PASSWORD", APP)
            .withCopyFileToContainer(MountableFile.forClasspathResource("init.sql"),
                    "/docker-entrypoint-initdb.d/init.sql");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        DB.start();
        registry.add("DB_HOST", DB::getHost);
        registry.add("DB_PORT", DB::getFirstMappedPort);
        registry.add("APP_PASSWORD", () -> APP);
        registry.add("MIGRATION_PASSWORD", () -> SECRET);
    }

    private WebTestClient http;

    @BeforeEach
    void setup(@Autowired ApplicationContext context) {
        http = WebTestClient.bindToApplicationContext(context).configureClient().baseUrl("https://localhost").build();
    }

    record Session(String cookie, String token, String email) {}
    record Token(String token) {}

    private Session login() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID().toString();
        try (var connection = DriverManager.getConnection(DB.getJdbcUrl(), "cu_migrator", SECRET);
             var statement = connection.prepareStatement(
                     "INSERT INTO finance.owner(id, display_name, email, password_hash) VALUES (?, 'Test', ?, ?)")) {
            statement.setObject(1, UUID.randomUUID());
            statement.setString(2, email);
            statement.setString(3, new BCryptPasswordEncoder(4).encode(password));
            statement.executeUpdate();
        }
        var initial = http.get().uri(API + "/auth/csrf").exchange().expectStatus().isOk()
                .expectBody(Token.class).returnResult();
        var cookie = initial.getResponseCookies().getFirst(COOKIE);
        assertNotNull(cookie);
        assertTrue(cookie.isSecure() && cookie.isHttpOnly());
        assertEquals("/", cookie.getPath());
        assertEquals("Lax", cookie.getSameSite());
        var token = initial.getResponseBody().token();
        var result = http.post().uri(API + "/auth/login").cookie(COOKIE, cookie.getValue()).header(CSRF, token)
                .bodyValue(Map.of("email", email, "password", password)).exchange().expectStatus().isNoContent()
                .expectBody().returnResult();
        String id = result.getResponseCookies().getFirst(COOKIE).getValue();
        assertNotEquals(cookie.getValue(), id);
        http.post().uri(API + "/auth/logout").cookie(COOKIE, id).header(CSRF, token).exchange()
                .expectStatus().isForbidden();
        var fresh = http.get().uri(API + "/auth/csrf").cookie(COOKIE, id).exchange().expectStatus().isOk()
                .expectBody(Token.class).returnResult();
        var renewed = fresh.getResponseCookies().getFirst(COOKIE);
        return new Session(renewed == null ? id : renewed.getValue(), fresh.getResponseBody().token(), email);
    }

    @Test
    void isolatesProfilesAndInvalidatesSession() throws Exception {
        String profile = API + "/users/me";
        http.get().uri(profile).exchange().expectStatus().isUnauthorized();
        http.post().uri(API + "/auth/login").exchange().expectStatus().isForbidden();
        var first = login();
        var second = login();
        for (var user : new Session[]{first, second}) {
            http.get().uri(profile).cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk()
                    .expectBody().jsonPath("$.email").isEqualTo(user.email())
                    .jsonPath("$.currency").isEqualTo("COP").jsonPath("$.timeZone").isEqualTo("America/Bogota")
                    .jsonPath("$.passwordHash").doesNotExist();
        }
        http.post().uri(API + "/auth/logout").cookie(COOKIE, first.cookie()).header(CSRF, first.token())
                .exchange().expectStatus().isNoContent();
        http.get().uri(profile).cookie(COOKIE, first.cookie()).exchange().expectStatus().isUnauthorized();
        http.get().uri(profile).cookie(COOKIE, second.cookie()).exchange().expectStatus().isOk();
    }
}
