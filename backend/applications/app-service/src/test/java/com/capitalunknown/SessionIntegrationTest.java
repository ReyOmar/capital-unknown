package com.capitalunknown;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.gateways.AccountGateway;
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

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.util.List;
import java.util.concurrent.CompletableFuture;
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

    @Test
    void rollsBackAnInterruptedChangeAndAllowsRetry(@Autowired AccountGateway gateway) throws Exception {
        var user = login();
        var profile = getProfile(user);
        var account = Account.open(profile.id(), "Test", Account.Kind.CASH, "COP", "10");
        var intent = new AccountGateway.Intent(profile.id(), "POST /accounts", UUID.randomUUID(), "CASH|COP|10.00|Test");
        StepVerifier.create(gateway.write(intent, () -> gateway.insert(account)
                        .then(Mono.error(new IllegalStateException("interrupted")))))
                .expectErrorMessage("interrupted").verify();
        StepVerifier.create(gateway.list(profile.id(), false)).verifyComplete();
        StepVerifier.create(gateway.write(intent, () -> gateway.insert(account))).expectNext(account).verifyComplete();
    }

    record Profile(UUID id, String name, String email, String currency, String timeZone) {}

    private Profile getProfile(Session user) {
        return http.get().uri(API + "/users/me").cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk()
                .expectBody(Profile.class).returnResult().getResponseBody();
    }

    private static final String ACCOUNTS = API + "/accounts";
    private static final String KEY = "Idempotency-Key";

    record View(UUID id, String name, String kind, String currency, boolean archived, long version,
                String signedOpening, String balance, String createdAt) {}

    private WebTestClient.ResponseSpec create(Session user, UUID key, String kind, Object amount) {
        return http.post().uri(ACCOUNTS).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(Map.of("name", "Test", "currency", "COP",
                        "kind", kind, "opening", amount)).exchange();
    }

    private WebTestClient.ResponseSpec patch(Session user, UUID id, UUID key, String name, boolean archive, int version) {
        return http.patch().uri(ACCOUNTS + "/" + id).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(Map.of("name", name, "archived", archive, "version", version))
                .exchange();
    }

    private WebTestClient.ResponseSpec get(Session user, String suffix) {
        return http.get().uri(ACCOUNTS + suffix).cookie(COOKIE, user.cookie()).exchange();
    }

    @Test
    void isolatesOwnersAndPreservesPrecision() throws Exception {
        var first = login();
        var second = login();
        var key = UUID.randomUUID();
        String max = "99999999999999999.99";
        var account = create(first, key, "SAVINGS", max).expectStatus().isCreated()
                .expectBody(View.class).returnResult().getResponseBody();
        assertEquals(max, account.balance());
        assertEquals(max, account.signedOpening());
        get(first, "/" + account.id()).expectStatus().isOk().expectBody().jsonPath("$.balance").isEqualTo(max)
                .jsonPath("$.ownerId").doesNotExist();
        get(second, "").expectStatus().isOk().expectBody().json("[]");
        for (var id : List.of(account.id(), UUID.randomUUID())) {
            get(second, "/" + id).expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");
            patch(second, id, key, "Other", true, 1).expectStatus().isNotFound()
                    .expectBody().jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");
        }
        get(first, "/" + account.id()).expectStatus().isOk().expectBody(View.class).isEqualTo(account);
        create(second, key, "CASH", "1").expectStatus().isCreated();
        get(first, "").expectStatus().isOk().expectBodyList(View.class).hasSize(1);
    }

    @Test
    void validatesInputBeforePersisting() throws Exception {
        var user = login();
        var key = UUID.randomUUID();
        http.get().uri(ACCOUNTS).exchange().expectStatus().isUnauthorized();
        http.post().uri(ACCOUNTS).cookie(COOKIE, user.cookie()).exchange().expectStatus().isForbidden();
        var request = Map.of("name", "A", "kind", "CASH", "opening", "1", "currency", "COP");
        http.post().uri(ACCOUNTS).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .bodyValue(request).exchange().expectStatus().isBadRequest();
        var forged = new java.util.HashMap<>(request);
        forged.put("ownerId", UUID.randomUUID().toString());
        http.post().uri(ACCOUNTS).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(forged).exchange().expectStatus().isBadRequest();
        create(user, key, "CASH", 100).expectStatus().isBadRequest();
        create(user, key, "CASH", "1.001").expectStatus().isEqualTo(422)
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_OPENING");
        get(user, "?archived=no").expectStatus().isBadRequest();
        get(user, "").expectStatus().isOk().expectBody().json("[]");
        create(user, key, "CASH", "1").expectStatus().isCreated();
    }

    @Test
    void replaysOriginalResultAndAllowsOnlyOneConcurrentEdit() throws Exception {
        var user = login();
        var key = UUID.randomUUID();
        var cash = create(user, key, "CASH", "100").expectStatus().isCreated()
                .expectBody(View.class).returnResult().getResponseBody();
        var debt = create(user, UUID.randomUUID(), "CREDIT_CARD", "40").expectStatus().isCreated()
                .expectBody(View.class).returnResult().getResponseBody();
        assertEquals("-40.00", debt.balance());
        assertEquals(new BigDecimal("60.00"), new BigDecimal(cash.balance()).add(new BigDecimal(debt.balance())));
        var requests = List.of("A", "B").stream().map(name -> CompletableFuture.supplyAsync(() ->
                patch(user, cash.id(), UUID.randomUUID(), name, false, 1)
                        .expectBody().returnResult().getStatus().value())).toList();
        assertEquals(List.of(200, 409), requests.stream().map(CompletableFuture::join).sorted().toList());
        var archived = patch(user, cash.id(), key, "Final", true, 2).expectStatus().isOk()
                .expectBody(View.class).returnResult().getResponseBody();
        assertEquals(3, archived.version());
        assertEquals(cash.balance(), archived.balance());
        patch(user, cash.id(), key, "Final", true, 2).expectStatus().isOk().expectBody(View.class).isEqualTo(archived);
        patch(user, cash.id(), UUID.randomUUID(), "Again", false, 3).expectStatus().isEqualTo(409);
        create(user, key, "CASH", "100.00").expectStatus().isCreated().expectBody(View.class).isEqualTo(cash);
        create(user, key, "CASH", "101").expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("IDEMPOTENCY_CONFLICT");
        get(user, "?archived=true").expectStatus().isOk().expectBodyList(View.class).isEqualTo(List.of(archived));
        get(user, "").expectStatus().isOk().expectBodyList(View.class).isEqualTo(List.of(debt));
    }
}
