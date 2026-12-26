package com.capitalunknown;

import com.capitalunknown.model.catalog.CatalogFailure;
import com.capitalunknown.model.catalog.Classification;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.usecase.catalog.CatalogUseCases;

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

    record Label(UUID id, String name, String color, String icon, String kind, boolean archived, long version) {}

    private List<Label> labels(Session user, String path) {
        return http.get().uri(API + path).cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk()
                .expectBodyList(Label.class).returnResult().getResponseBody();
    }

    private WebTestClient.ResponseSpec add(Session user, String path, UUID key, Map<String, String> body) {
        return http.post().uri(API + path).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(body).exchange();
    }

    private WebTestClient.ResponseSpec revise(Session user, String path, Label label, boolean archive) {
        return http.patch().uri(API + path + "/" + label.id()).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, UUID.randomUUID().toString()).bodyValue(Map.of("name", "Nuevo", "color", "#445566",
                        "icon", "X", "version", label.version(), "archived", archive)).exchange();
    }

    @Test
    void seedsPrivateCatalogsAndPreservesHistoricalTags(@Autowired CatalogUseCases catalog) throws Exception {
        var a = login();
        var b = login();
        var owner = getProfile(a).id();
        var defaults = labels(a, "/categories");
        assertEquals(12, defaults.stream().filter(c -> c.kind().equals("EXPENSE")).count());
        assertEquals(6, defaults.stream().filter(c -> c.kind().equals("INCOME")).count());
        assertEquals(18, labels(b, "/categories").size());
        var key = UUID.randomUUID();
        var category = add(a, "/categories", key, Map.of("kind", "EXPENSE", "name", "Viajes",
                "icon", "V", "color", "#aabbcc")).expectStatus().isCreated().expectBody(Label.class)
                .returnResult().getResponseBody();
        assertEquals("#AABBCC", category.color());
        revise(b, "/categories", category, false).expectStatus().isNotFound();
        var body = Map.of("name", "Trabajo", "icon", "T", "color", "#123456");
        var tag = add(a, "/tags", key, body).expectStatus().isCreated().expectBody(Label.class)
                .returnResult().getResponseBody();
        var other = add(a, "/tags", UUID.randomUUID(), Map.of("name", "Hotel", "icon", "H", "color", "#123456"))
                .expectStatus().isCreated().expectBody(Label.class).returnResult().getResponseBody();
        revise(b, "/tags", tag, false).expectStatus().isNotFound();
        revise(a, "/categories", tag, true).expectStatus().isNotFound();
        assertTrue(labels(b, "/tags").isEmpty());
        var movement = UUID.randomUUID();
        var selection = new Classification(movement, 1, Item.Kind.EXPENSE, category.id(), List.of(tag.id(), other.id()));
        StepVerifier.create(catalog.classify(owner, selection)).expectNext(selection).verifyComplete();
        StepVerifier.create(catalog.classify(getProfile(b).id(), selection)).expectError(CatalogFailure.class).verify();
        var changed = revise(a, "/tags", tag, false).expectStatus().isOk().expectBody(Label.class)
                .returnResult().getResponseBody();
        revise(a, "/tags", tag, true).expectStatus().isEqualTo(409);
        revise(a, "/tags", changed, true).expectStatus().isOk();
        assertEquals(List.of(other), labels(a, "/tags"));
        assertEquals("Nuevo", labels(a, "/tags?archived=true").getFirst().name());
        add(a, "/tags", key, body).expectStatus().isCreated().expectBody(Label.class).isEqualTo(tag);
        add(a, "/tags", key, Map.of("name", "ABC", "icon", "T", "color", "#123456")).expectStatus().isEqualTo(409);
        var invalid = new Classification(UUID.randomUUID(), 1, Item.Kind.EXPENSE, category.id(), List.of(other.id(), tag.id()));
        StepVerifier.create(catalog.classify(owner, invalid)).expectError(CatalogFailure.class).verify();
        StepVerifier.create(catalog.history(owner, invalid.movement(), 1)).verifyComplete();
        var wrongKind = new Classification(UUID.randomUUID(), 1, Item.Kind.INCOME, category.id(), List.of());
        StepVerifier.create(catalog.classify(owner, wrongKind)).expectError(CatalogFailure.class).verify();
        revise(a, "/categories", category, true).expectStatus().isOk();
        var retained = new Classification(movement, 2, Item.Kind.EXPENSE, category.id(), selection.tags());
        StepVerifier.create(catalog.classify(owner, retained)).expectNext(retained).verifyComplete();
        StepVerifier.create(catalog.history(owner, movement, 2).map(i -> i.style().name()))
                .expectNext("Viajes", "Hotel", "Trabajo").verifyComplete();
        StepVerifier.create(catalog.history(owner, movement, 1).map(i -> i.style().name()))
                .expectNext("Viajes", "Hotel", "Trabajo").verifyComplete();
        StepVerifier.create(catalog.history(getProfile(b).id(), movement, 1)).verifyComplete();
        add(a, "/tags", UUID.randomUUID(), Map.of("name", "ABC", "icon", "T", "color", "red"))
                .expectStatus().isEqualTo(422);
        add(a, "/tags", UUID.randomUUID(), Map.of("ownerId", owner.toString())).expectStatus().isBadRequest();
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
