package com.capitalunknown;

import com.capitalunknown.model.catalog.CatalogFailure;
import com.capitalunknown.model.catalog.Classification;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.usecase.catalog.CatalogUseCases;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.owner.Preferences;
import com.capitalunknown.model.account.gateways.AccountGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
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

import static org.junit.jupiter.api.Assertions.assertFalse;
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
        http = WebTestClient.bindToApplicationContext(context).configureClient()
                .baseUrl("https://localhost").responseTimeout(java.time.Duration.ofSeconds(25)).build();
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

    private void expectHidden(WebTestClient.ResponseSpec response) {
        response.expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectBody(Map.class).isEqualTo(Map.of("type", "about:blank", "status", 404,
                        "title", "Not Found", "code", "RESOURCE_NOT_FOUND"));
    }

    @Test
    void foreignResourcesMatchMissingOnesAndLeaveBothLedgersIntact() throws Exception {
        var first = login();
        var second = login();
        var cash = account(first, "CASH", "100");
        var savings = account(second, "SAVINGS", "80");
        var key = UUID.randomUUID();
        var transaction = post(first, key, entry(cash, "EXPENSE", category(first, "EXPENSE"), "12.34"))
                .expectStatus().isCreated().expectBody(Posting.class).returnResult().getResponseBody();
        var correction = Map.<String, Object>of("version", 1, "amount", "1", "currency", "COP",
                "categoryId", category(second, "EXPENSE"), "description", "Test", "effectiveDate", "2025-01-12");

        for (var id : List.of(cash, UUID.randomUUID())) {
            expectHidden(get(second, "/" + id));
            expectHidden(patch(second, id, UUID.randomUUID(), "Change", true, 1));
            expectHidden(transfer(second, UUID.randomUUID(), savings, id, "5"));
            expectHidden(transfer(second, UUID.randomUUID(), id, savings, "5"));
        }
        for (var id : List.of(transaction.id(), UUID.randomUUID())) {
            expectHidden(query(second, "/" + id));
            expectHidden(query(second, "/" + id + "/history"));
            expectHidden(correct(second, id, UUID.randomUUID(), correction));
            expectHidden(cancel(second, id, UUID.randomUUID(), 1));
        }
        balance(first, cash, "87.66");
        balance(second, savings, "80.00");
        query(first, "/" + transaction.id()).expectStatus().isOk().expectBody(Posting.class).isEqualTo(transaction);
        query(second, "").expectStatus().isOk().expectBody().jsonPath("$.total").isEqualTo(0);
        assertEquals(download(second, "/template"), download(second, "/export"));
        post(second, key, entry(savings, "INCOME", category(second, "INCOME"), "5"))
                .expectStatus().isCreated();
        balance(second, savings, "85.00");
        balance(first, cash, "87.66");
    }

    @Test
    void rejectsForeignOriginBeforeMutationEvenWithValidSessionAndCsrf() throws Exception {
        var user = login();
        var request = Map.of("name", "Test", "kind", "CASH", "opening", "8", "currency", "COP");
        var key = UUID.randomUUID().toString();
        http.post().uri(ACCOUNTS).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header("Origin", "https://other.example").header(KEY, key).bodyValue(request)
                .exchange().expectStatus().isForbidden()
                .expectHeader().doesNotExist("Access-Control-Allow-Origin")
                .expectHeader().valueEquals("Cache-Control", "no-store");
        get(user, "").expectStatus().isOk().expectBodyList(View.class).hasSize(0);
        http.post().uri(ACCOUNTS).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header("Origin", "https://localhost").header(KEY, key).bodyValue(request)
                .exchange().expectStatus().isCreated();
        get(user, "").expectStatus().isOk().expectBodyList(View.class).hasSize(1);
    }

    @Test
    void appliesPrivacyHeadersToSecurityRejectionsAndTokenResponses() {
        http.get().uri(API + "/auth/csrf").exchange().expectStatus().isOk()
                .expectHeader().valueEquals("Cache-Control", "no-store");
        http.get().uri(CSV + "/export").exchange().expectStatus().isUnauthorized()
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectHeader().valueEquals("Referrer-Policy", "no-referrer")
                .expectBody().jsonPath("$.code").isEqualTo("UNAUTHORIZED");
        http.post().uri(ACCOUNTS).exchange().expectStatus().isForbidden()
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectHeader().valueEquals("Referrer-Policy", "no-referrer")
                .expectBody().jsonPath("$.code").isEqualTo("FORBIDDEN");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void rejectsInvalidFinancialDataWithoutEchoingIt(CapturedOutput logs) throws Exception {
        var user = login();
        var marker = "private-" + UUID.randomUUID();
        var key = UUID.randomUUID();
        var amount = "8491023.456";
        var id = account(user, "CASH", "70");
        var body = entry(id, "EXPENSE", category(user, "EXPENSE"), "0");
        body.put("description", marker);
        body.put("notes", marker);
        post(user, key, body).expectStatus().isEqualTo(422)
                .expectBody(Map.class).isEqualTo(Map.of("type", "about:blank", "status", 422,
                        "title", "Unprocessable Content", "code", "INVALID_AMOUNT"));
        body.put("amount", amount);
        body.put("ownerId", marker);
        post(user, UUID.randomUUID(), body).expectStatus().isBadRequest()
                .expectBody(Map.class).isEqualTo(Map.of("type", "about:blank", "status", 400,
                        "title", "Bad Request", "code", "BAD_REQUEST"));
        balance(user, id, "70.00");
        for (String value : List.of(marker, amount, user.email(), user.cookie(), user.token(), key.toString(), APP, SECRET)) {
            assertFalse(logs.getAll().contains(value), "Sensitive test data appeared in application output");
        }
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
        var cash = account(a, "CASH", "100");
        var tagged = entry(cash, "EXPENSE", category.id(), "80");
        tagged.put("tagIds", List.of(tag.id(), other.id()));
        var movement = post(a, key, tagged).expectStatus().isCreated().expectBody(Posting.class)
                .returnResult().getResponseBody().id();
        var selection = new Classification(movement, 1, Item.Kind.EXPENSE, category.id(), List.of(tag.id(), other.id()));
        query(a, "?tagId=" + tag.id() + "&tagId=" + other.id()).expectStatus().isOk().expectBody()
                .jsonPath("$.total").isEqualTo(1).jsonPath("$.items[0].amount").isEqualTo("80.00");
        balance(a, cash, "20.00");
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
        tagged.remove("accountId");
        tagged.remove("kind");
        tagged.put("version", 1);
        correct(a, movement, key, tagged).expectStatus().isOk();
        StepVerifier.create(catalog.history(owner, movement, 2).map(i -> i.style().name()))
                .expectNext("Viajes", "Hotel", "Trabajo").verifyComplete();
        StepVerifier.create(catalog.history(owner, movement, 1).map(i -> i.style().name()))
                .expectNext("Viajes", "Hotel", "Trabajo").verifyComplete();
        StepVerifier.create(catalog.history(getProfile(b).id(), movement, 1)).verifyComplete();
        add(a, "/tags", UUID.randomUUID(), Map.of("name", "ABC", "icon", "T", "color", "red"))
                .expectStatus().isEqualTo(422);
        add(a, "/tags", UUID.randomUUID(), Map.of("ownerId", owner.toString())).expectStatus().isBadRequest();
    }

    record Profile(UUID id, String name, String email, String currency, String timeZone, Preferences preferences) {}

    private WebTestClient.ResponseSpec preferences(Session user, UUID key, Object body) {
        return http.put().uri(API + "/users/me/preferences").cookie(COOKIE, user.cookie())
                .header(CSRF, user.token()).header(KEY, key.toString()).bodyValue(body).exchange();
    }

    @Test
    void preferencesPersistOnlyForTheAuthenticatedProfileAndRejectStaleChanges() throws Exception {
        var first = login();
        var second = login();
        var key = UUID.randomUUID();
        var settings = Map.of("theme", "DARK", "textSize", "LARGE", "contrast", true,
                "reducedMotion", true, "privacy", true, "version", 1);
        var path = API + "/users/me/preferences";
        http.put().uri(path).cookie(COOKIE, first.cookie()).header(KEY, key.toString())
                .bodyValue(settings).exchange().expectStatus().isForbidden();
        preferences(first, key, settings).expectStatus().isOk().expectBody().jsonPath("$.version").isEqualTo(2);
        preferences(first, key, settings).expectStatus().isOk().expectBody().jsonPath("$.version").isEqualTo(2);
        var saved = getProfile(first).preferences();
        assertEquals(new Preferences(Preferences.Theme.DARK, Preferences.Size.LARGE, true, true, true, 2), saved);
        assertEquals(Preferences.defaults(), getProfile(second).preferences());
        var changed = new java.util.HashMap<String, Object>(settings);
        changed.put("privacy", false);
        preferences(first, key, changed).expectStatus().isEqualTo(409);
        preferences(first, UUID.randomUUID(), changed).expectStatus().isEqualTo(409);
        changed.put("version", 2);
        changed.put("privacy", "false");
        preferences(first, UUID.randomUUID(), changed).expectStatus().isBadRequest();
        changed.put("privacy", false);
        changed.put("textSize", "HUGE");
        preferences(first, UUID.randomUUID(), changed).expectStatus().isBadRequest();
        assertEquals(saved, getProfile(first).preferences());
    }

    private Profile getProfile(Session user) {
        return http.get().uri(API + "/users/me").cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk()
                .expectBody(Profile.class).returnResult().getResponseBody();
    }

    private static final String TX = API + "/transactions";

    record Posting(UUID id, UUID accountId, String kind, String amount, String currency, String effectiveDate,
                   String description, String notes, UUID categoryId, UUID destinationId, List<UUID> tagIds, long version, String status,
                   String createdAt, String updatedAt) {}

    private UUID account(Session user, String kind, String opening) {
        return create(user, UUID.randomUUID(), kind, opening).expectStatus().isCreated()
                .expectBody(View.class).returnResult().getResponseBody().id();
    }

    private WebTestClient.ResponseSpec transfer(Session user, UUID key, UUID source, UUID target, String amount) {
        return http.post().uri(API + "/transfers").cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(Map.of("accountId", source, "destinationId", target,
                        "currency", "COP", "amount", amount, "description", "Traslado", "effectiveDate", "2025-01-12"))
                .exchange();
    }

    @Test
    void concurrentRetriesShareOneTransferAndBothEffects() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "80");
        var target = account(user, "SAVINGS", "0");
        var key = UUID.randomUUID();
        var pending = List.of("30", "30.00").stream().map(amount -> CompletableFuture.supplyAsync(() ->
                transfer(user, key, cash, target, amount).expectStatus().isCreated().expectBody(Posting.class)
                        .returnResult().getResponseBody())).toList();
        var rows = pending.stream().map(CompletableFuture::join).toList();
        assertEquals(rows.getFirst(), rows.getLast());
        var id = rows.getFirst().id();
        for (var account : List.of(cash, target)) {
            query(user, "?accountId=" + account).expectBody().jsonPath("$.total").isEqualTo(1)
                    .jsonPath("$.items[0].id").isEqualTo(id.toString())
                    .jsonPath("$.items[0].destinationId").isEqualTo(target.toString())
                    .jsonPath("$.items[0].kind").isEqualTo("TRANSFER");
        }
        transfer(user, key, cash, target, "31").expectStatus().isEqualTo(409);
        balance(user, cash, "50.00");
        balance(user, target, "30.00");
        var undo = UUID.randomUUID();
        cancel(user, id, undo, 1).expectStatus().isOk();
        cancel(user, id, undo, 1).expectStatus().isOk();
        transfer(user, key, cash, target, "30").expectStatus().isCreated();
        balance(user, cash, "80.00");
        balance(user, target, "0.00");
    }

    @Test
    void rejectsInvalidTargetsAndSerializesCardPayments() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "100");
        var card = account(user, "CREDIT_CARD", "40");
        var foreign = account(login(), "CASH", "0");
        var full = account(user, "SAVINGS", "99999999999999999.99");
        transfer(user, UUID.randomUUID(), cash, foreign, "1").expectStatus().isNotFound();
        transfer(user, UUID.randomUUID(), cash, cash, "1").expectStatus().isEqualTo(422);
        transfer(user, UUID.randomUUID(), card, cash, "1").expectStatus().isEqualTo(422);
        transfer(user, UUID.randomUUID(), cash, full, "1").expectStatus().isEqualTo(422);
        balance(user, full, "99999999999999999.99");
        balance(user, cash, "100.00");
        var payments = List.of("30", "30.00").stream().map(amount -> CompletableFuture.supplyAsync(() ->
                transfer(user, UUID.randomUUID(), cash, card, amount).expectBody().returnResult().getStatus().value()))
                .toList();
        assertEquals(List.of(201, 422), payments.stream().map(CompletableFuture::join).sorted().toList());
        balance(user, cash, "70.00");
        balance(user, card, "-10.00");
        query(user, "").expectBody().jsonPath("$.total").isEqualTo(1);
    }

    @Test
    void failedRevisionLeavesNeitherHeaderNorEffects() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "80");
        var target = account(user, "SAVINGS", "0");
        var key = UUID.randomUUID();
        try (var connection = DriverManager.getConnection(DB.getJdbcUrl(), "cu_migrator", SECRET);
             var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE finance.movement_revision ADD CONSTRAINT test_failure "
                    + "CHECK (request_key <> '" + key + "')");
            try {
                transfer(user, key, cash, target, "30").expectStatus().isEqualTo(503);
                balance(user, cash, "80.00");
                balance(user, target, "0.00");
                try (var rows = statement.executeQuery("SELECT count(*) FROM finance.movement WHERE account_id='"
                        + cash + "'")) {
                    assertTrue(rows.next());
                    assertEquals(0, rows.getInt(1));
                }
            } finally {
                statement.execute("ALTER TABLE finance.movement_revision DROP CONSTRAINT test_failure");
            }
        }
        transfer(user, key, cash, target, "30").expectStatus().isCreated();
    }

    @Test
    void mvpKeepsSpendingAndNetWorthUnchangedByTransfers() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "100000");
        var savings = account(user, "SAVINGS", "0");
        var food = category(user, "EXPENSE");
        post(user, UUID.randomUUID(), entry(cash, "EXPENSE", food, "20000")).expectStatus().isCreated();
        var id = transfer(user, UUID.randomUUID(), cash, savings, "30000").expectStatus().isCreated()
                .expectBody(Posting.class).returnResult().getResponseBody().id();
        balance(user, cash, "50000.00");
        balance(user, savings, "30000.00");
        query(user, "?categoryId=" + food).expectBody().jsonPath("$.total").isEqualTo(1)
                .jsonPath("$.items[0].amount").isEqualTo("20000.00");
        query(user, "").expectBody().jsonPath("$.total").isEqualTo(2);
        correct(user, id, UUID.randomUUID(), Map.of("version", 1, "currency", "COP", "description", "Cambio",
                "categoryId", food, "amount", "15", "effectiveDate", "2025-01-12")).expectStatus().isEqualTo(422);
        patch(user, savings, UUID.randomUUID(), "Reserva", true, 1).expectStatus().isOk();
        transfer(user, UUID.randomUUID(), cash, savings, "1").expectStatus().isEqualTo(422);
        cancel(user, id, UUID.randomUUID(), 1).expectStatus().isOk();
        balance(user, cash, "80000.00");
        balance(user, savings, "0.00");
    }

    private WebTestClient.BodyContentSpec dashboard(Session user) {
        return http.get().uri(API + "/dashboard").cookie(COOKIE, user.cookie()).exchange()
                .expectStatus().isOk().expectBody();
    }

    @Test
    void dashboardSeparatesMonthlyFlowsFromCurrentBalances() throws Exception {
        http.get().uri(API + "/dashboard").exchange().expectStatus().isUnauthorized();
        var user = login();
        var first = java.time.LocalDate.now(java.time.ZoneId.of("America/Bogota")).withDayOfMonth(1);
        var cash = account(user, "CASH", "80");
        var savings = account(user, "SAVINGS", "0");
        account(user, "CREDIT_CARD", "40");
        var expense = entry(cash, "EXPENSE", category(user, "EXPENSE"), "30");
        expense.put("effectiveDate", first.toString());
        post(user, UUID.randomUUID(), expense).expectStatus().isCreated();
        dashboard(user).jsonPath("$.balance").isEqualTo("-30.00").jsonPath("$.savingsRate").doesNotExist();
        var income = entry(cash, "INCOME", category(user, "INCOME"), "100");
        income.put("effectiveDate", first.toString());
        post(user, UUID.randomUUID(), income).expectStatus().isCreated();
        expense.put("effectiveDate", first.minusDays(1).toString());
        post(user, UUID.randomUUID(), expense).expectStatus().isCreated();
        http.post().uri(API + "/transfers").cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, UUID.randomUUID().toString()).bodyValue(Map.of("accountId", cash, "destinationId", savings,
                        "currency", "COP", "amount", "20", "description", "Traslado", "effectiveDate", first.toString()))
                .exchange().expectStatus().isCreated();
        dashboard(user).jsonPath("$.income").isEqualTo("100.00").jsonPath("$.expenses").isEqualTo("30.00")
                .jsonPath("$.balance").isEqualTo("70.00").jsonPath("$.savingsRate").isEqualTo("70.00")
                .jsonPath("$.netWorth").isEqualTo("80.00").jsonPath("$.available").isEqualTo("120.00")
                .jsonPath("$.recent.length()").isEqualTo(4).jsonPath("$.recent[0].kind").isEqualTo("TRANSFER");
        dashboard(login()).jsonPath("$.accounts").isEmpty().jsonPath("$.recent").isEmpty()
                .jsonPath("$.netWorth").isEqualTo("0.00").jsonPath("$.expenses").isEqualTo("0.00");
    }

    @Test
    void dashboardCountsOnlyCurrentPostedRevisionsBeyondRecentLimit() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "0");
        var food = category(user, "EXPENSE");
        var today = java.time.LocalDate.now(java.time.ZoneId.of("America/Bogota")).toString();
        var body = entry(cash, "EXPENSE", food, "1.01");
        body.put("effectiveDate", today);
        for (int i = 0; i < 6; i++) {
            post(user, UUID.randomUUID(), body).expectStatus().isCreated();
        }
        var id = post(user, UUID.randomUUID(), body).expectBody(Posting.class).returnResult().getResponseBody().id();
        correct(user, id, UUID.randomUUID(), Map.of("version", 1, "amount", "2.03", "effectiveDate", today,
                "categoryId", food, "currency", "COP", "description", "Cambio")).expectStatus().isOk();
        dashboard(user).jsonPath("$.expenses").isEqualTo("8.09").jsonPath("$.recent.length()").isEqualTo(5);
        cancel(user, id, UUID.randomUUID(), 2).expectStatus().isOk();
        dashboard(user).jsonPath("$.expenses").isEqualTo("6.06").jsonPath("$.available").isEqualTo("-6.06");
    }

    private WebTestClient.ResponseSpec report(Session user, String range) {
        return http.get().uri(API + "/reports?" + range).cookie(COOKIE, user.cookie()).exchange();
    }

    @Test
    void reportsCompareEqualPeriodsWithoutMultiplyingTaggedExpenses() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "50");
        var savings = account(user, "SAVINGS", "0");
        var tags = List.of("Casa", "Viaje").stream().map(name -> add(user, "/tags", UUID.randomUUID(),
                Map.of("name", name, "icon", "T", "color", "#123456")).expectStatus().isCreated()
                .expectBody(Label.class).returnResult().getResponseBody().id()).toList();
        var expense = entry(cash, "EXPENSE", category(user, "EXPENSE"), "80");
        expense.put("tagIds", tags);
        var id = post(user, UUID.randomUUID(), expense).expectStatus().isCreated()
                .expectBody(Posting.class).returnResult().getResponseBody().id();
        expense.remove("tagIds");
        expense.put("amount", "20");
        post(user, UUID.randomUUID(), expense).expectStatus().isCreated();
        expense.put("effectiveDate", "2024-12-31");
        post(user, UUID.randomUUID(), expense).expectStatus().isCreated();
        post(user, UUID.randomUUID(), entry(cash, "INCOME", category(user, "INCOME"), "150")).expectStatus().isCreated();
        transfer(user, UUID.randomUUID(), cash, savings, "5").expectStatus().isCreated();
        var range = "from=2025-01&to=2025-02";
        report(user, range).expectStatus().isOk().expectBody()
                .jsonPath("$.current.expenses").isEqualTo("100.00").jsonPath("$.current.balance").isEqualTo("50.00")
                .jsonPath("$.previousFrom").isEqualTo("2024-11").jsonPath("$.previous.expenses").isEqualTo("20.00")
                .jsonPath("$.change.expenses").isEqualTo("80.00").jsonPath("$.months.length()").isEqualTo(2)
                .jsonPath("$.months[1].totals.expenses").isEqualTo("0.00")
                .jsonPath("$.categories[0].amount").isEqualTo("100.00").jsonPath("$.tags.length()").isEqualTo(3)
                .jsonPath("$.tags[0].share").isEqualTo("80.00").jsonPath("$.tags[1].amount").isEqualTo("80.00")
                .jsonPath("$.tags[2].name").isEqualTo("Sin etiqueta");
        report(login(), range).expectBody().jsonPath("$.tags").isEmpty().jsonPath("$.current.income").isEqualTo("0.00");
        cancel(user, id, UUID.randomUUID(), 1).expectStatus().isOk();
        report(user, range).expectBody().jsonPath("$.tags.length()").isEqualTo(1)
                .jsonPath("$.current.expenses").isEqualTo("20.00");
    }

    @Test
    void reportsRequireSessionAndValidCalendarRange() throws Exception {
        var user = login();
        http.get().uri(API + "/reports?from=2025-01&to=2025-01").exchange().expectStatus().isUnauthorized();
        for (var range : List.of("2025-13&to=2025-01", "2025-02&to=2025-01", "2024-01&to=2025-01",
                "9999-01&to=9999-01")) {
            report(user, "from=" + range).expectStatus().isBadRequest();
        }
    }

    private WebTestClient.ResponseSpec budget(Session user, UUID key, UUID target, String month, Object limit, int version) {
        return http.put().uri(API + "/budgets").cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(Map.of("month", month, "targetId", target, "currency", "COP",
                        "limit", limit, "version", version)).exchange();
    }

    private WebTestClient.BodyContentSpec budgets(Session user, String month) {
        return http.get().uri(API + "/budgets?month=" + month).cookie(COOKIE, user.cookie()).exchange()
                .expectStatus().isOk().expectBody();
    }

    @Test
    void budgetVersionsAreMonthlyAndRetriesReturnOriginalResult() throws Exception {
        var user = login();
        var category = category(user, "EXPENSE");
        var key = UUID.randomUUID();
        budget(user, key, category, "2026-01", "100", 0).expectStatus().isOk()
                .expectBody().jsonPath("$.limit").isEqualTo("100.00").jsonPath("$.version").isEqualTo(1);
        var edits = List.of("150.01", "200.02").stream().map(limit -> CompletableFuture.supplyAsync(() ->
                budget(user, UUID.randomUUID(), category, "2026-01", limit, 1)
                        .expectBody().returnResult().getStatus().value())).toList();
        assertEquals(List.of(200, 409), edits.stream().map(CompletableFuture::join).sorted().toList());
        budget(user, key, category, "2026-01", "100.00", 0).expectStatus().isOk()
                .expectBody().jsonPath("$.version").isEqualTo(1);
        budget(user, key, category, "2026-01", "200", 0).expectStatus().isEqualTo(409);
        budget(user, UUID.randomUUID(), category, "2026-01", "20", 0).expectStatus().isEqualTo(409);
        budget(user, UUID.randomUUID(), category, "2026-02", "0.01", 0).expectStatus().isOk();
        budgets(user, "2026-01").jsonPath("$.length()").isEqualTo(1).jsonPath("$[0].version").isEqualTo(2);
        budgets(user, "2026-02").jsonPath("$[0].limit").isEqualTo("0.01");
    }

    @Test
    void budgetsRejectForeignArchivedIncomeAndInvalidAmounts() throws Exception {
        var user = login();
        var other = login();
        var tag = add(user, "/tags", UUID.randomUUID(), Map.of("name", "Viaje", "icon", "V", "color", "#123456"))
                .expectBody(Label.class).returnResult().getResponseBody();
        var key = UUID.randomUUID();
        http.get().uri(API + "/budgets?month=2026-03").exchange().expectStatus().isUnauthorized();
        http.put().uri(API + "/budgets").cookie(COOKIE, user.cookie()).exchange().expectStatus().isForbidden();
        budget(user, key, category(user, "INCOME"), "2026-03", "1", 0).expectStatus().isEqualTo(422);
        budget(user, key, tag.id(), "2026-13", "10", 0).expectStatus().isBadRequest();
        for (Object invalid : List.of("1.001", "-1", 10, "1e3")) {
            budget(user, key, tag.id(), "2026-03", invalid, 0).expectStatus().isBadRequest();
        }
        budget(user, key, tag.id(), "2026-03", "0", 0).expectStatus().isEqualTo(422);
        budget(user, key, tag.id(), "2026-03", "99999999999999999.99", 0).expectStatus().isOk()
                .expectBody().jsonPath("$.kind").isEqualTo("TAG");
        budget(other, key, tag.id(), "2026-03", "100", 1).expectStatus().isNotFound();
        budgets(other, "2026-03").jsonPath("$").isEmpty();
        budget(user, UUID.randomUUID(), tag.id(), "2026-03", "12.34", 1).expectStatus().isOk();
        revise(user, "/tags", tag, true).expectStatus().isOk();
        budget(user, UUID.randomUUID(), tag.id(), "2026-03", "9", 2).expectStatus().isEqualTo(422);
        budgets(user, "2026-03").jsonPath("$[0].limit").isEqualTo("12.34");
    }

    @Test
    void tracksOnlyMatchingPostedExpensesOncePerBudget() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "200");
        var category = category(user, "EXPENSE");
        var tag = add(user, "/tags", UUID.randomUUID(), Map.of("name", "Viaje", "icon", "V", "color", "#123456"))
                .expectBody(Label.class).returnResult().getResponseBody();
        for (var target : List.of(category, tag.id())) {
            http.put().uri(API + "/budgets").cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                    .header(KEY, UUID.randomUUID().toString()).bodyValue(Map.of("month", "2025-01", "targetId", target,
                            "currency", "COP", "limit", "100", "threshold", 60, "version", 0)).exchange()
                    .expectStatus().isOk();
        }
        var expense = entry(cash, "EXPENSE", category, "60");
        expense.put("tagIds", List.of(tag.id()));
        post(user, UUID.randomUUID(), expense).expectStatus().isCreated();
        budgets(user, "2025-01").jsonPath("$[0].status").isEqualTo("WARNING");
        expense.put("amount", "50");
        var id = post(user, UUID.randomUUID(), expense).expectBody(Posting.class).returnResult().getResponseBody().id();
        expense.put("effectiveDate", "2024-12-31");
        post(user, UUID.randomUUID(), expense).expectStatus().isCreated();
        budgets(user, "2025-01").jsonPath("$[0].remaining").isEqualTo("-10.00")
                .jsonPath("$[1].percent").isEqualTo("110.00").jsonPath("$[1].change").isEqualTo("60.00");
        cancel(user, id, UUID.randomUUID(), 1).expectStatus().isOk();
        budgets(user, "2025-01").jsonPath("$[0].spent").isEqualTo("60.00");
    }

    private WebTestClient.ResponseSpec recurring(Session user, String suffix, UUID key, Object body) {
        return http.post().uri(API + "/recurring" + suffix).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(body).exchange();
    }

    private WebTestClient.BodyContentSpec reminders(Session user) {
        return http.get().uri(API + "/recurring").cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk().expectBody();
    }

    private static final String CSV = API + "/exchange";
    private static final String HEADER = "fecha;tipo;cuenta;categoria;destino;importe_cop;descripcion;notas\n";

    record CsvLine(int row, List<String> fields, String error, boolean duplicate) {}
    record Preview(String fingerprint, List<CsvLine> rows) {}

    private WebTestClient.ResponseSpec exchange(Session user, String action, UUID key, Object body) {
        return http.post().uri(CSV + action).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(body).exchange();
    }

    private Preview preview(Session user, String text) {
        return exchange(user, "/preview", UUID.randomUUID(), Map.of("csv", text))
                .expectStatus().isOk().expectBody(Preview.class).returnResult().getResponseBody();
    }

    private String download(Session user, String action) {
        return http.get().uri(CSV + action).cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk()
                .expectHeader().valueEquals("Cache-Control", "no-store").expectBody(String.class).returnResult().getResponseBody();
    }

    @Test
    void csvPreviewDoesNotPostAndConcurrentRetriesOnlyPostChosenRows() throws Exception {
        var user = login();
        var other = login();
        var cash = account(user, "CASH", "100");
        var row = "2025-01-12;gasto;Test;" + category(user, "EXPENSE") + ";;10,05;=Prueba;@nota\n";
        var csv = HEADER + row + row + row.replace("10,05", "-1");
        var result = preview(user, csv);
        assertEquals(3, result.rows().size());
        assertTrue(result.rows().getFirst().duplicate() && result.rows().get(1).duplicate());
        assertEquals("INVALID_AMOUNT", result.rows().getLast().error());
        assertEquals("INVALID_ACCOUNT", preview(other, csv).rows().getFirst().error());
        balance(user, cash, "100.00");
        var key = UUID.randomUUID();
        var invalid = Map.of("csv", csv, "fingerprint", result.fingerprint(), "selected", List.of(2, 4));
        exchange(user, "/import", key, invalid).expectStatus().isEqualTo(422);
        balance(user, cash, "100.00");
        var selected = Map.of("csv", csv, "fingerprint", result.fingerprint(), "selected", List.of(3));
        var requests = List.of(key, key).stream().map(k -> CompletableFuture.supplyAsync(() ->
                exchange(user, "/import", k, selected).expectStatus().isOk().expectBody()
                        .jsonPath("$.imported").isEqualTo(1).returnResult().getStatus().value())).toList();
        assertEquals(List.of(200, 200), requests.stream().map(CompletableFuture::join).toList());
        balance(user, cash, "89.95");
        exchange(user, "/import", key, invalid).expectStatus().isEqualTo(409);
        assertTrue(preview(user, HEADER + row).rows().getFirst().duplicate());
        var output = download(user, "/export");
        assertTrue(output.contains("\"'=Prueba\";\"'@nota\""));
        assertEquals(2L, output.lines().count());
        assertEquals(download(other, "/template"), download(other, "/export"));
        query(user, "").expectBody().jsonPath("$.total").isEqualTo(1);
    }

    @Test
    void csvRejectsStaleWarningsAndRollsBackCombinedCardOverpayment() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "100");
        var card = account(user, "CREDIT_CARD", "50");
        var payment = "2025-01-12;transferencia;" + cash + ";;" + card + ";30;Pago;\n";
        var csv = HEADER + payment + payment.replace("Pago", "Otro");
        var view = preview(user, csv);
        var body = Map.of("csv", csv, "fingerprint", view.fingerprint(), "selected", List.of(2, 3));
        exchange(user, "/import", UUID.randomUUID(), body).expectStatus().isEqualTo(422);
        balance(user, cash, "100.00");
        balance(user, card, "-50.00");
        query(user, "").expectBody().jsonPath("$.total").isEqualTo(0);
        var one = Map.of("csv", csv, "fingerprint", view.fingerprint(), "selected", List.of(2));
        exchange(user, "/import", UUID.randomUUID(), one).expectStatus().isOk();
        exchange(user, "/import", UUID.randomUUID(), one).expectStatus().isEqualTo(409);
        balance(user, cash, "70.00");
        balance(user, card, "-20.00");
        assertTrue(download(user, "/export").contains("transferencia"));
    }

    record SavedId(UUID id) {}

    @Test
    void remindersPauseAndConfirmOnlyOnceEvenAfterVoiding() throws Exception {
        var user = login();
        var other = login();
        var cash = account(user, "CASH", "100");
        var key = UUID.randomUUID();
        var plan = Map.of("accountId", cash, "kind", "EXPENSE", "amount", "20", "currency", "COP",
                "categoryId", category(user, "EXPENSE"), "firstDate", "2025-01-31", "frequency", "MONTHLY",
                "description", "Suscripción");
        var id = recurring(user, "", key, plan).expectStatus().isCreated().expectBody(SavedId.class)
                .returnResult().getResponseBody().id();
        recurring(user, "", key, plan).expectStatus().isCreated().expectBody().jsonPath("$.id").isEqualTo(id.toString());
        recurring(other, "", key, plan).expectStatus().isNotFound();
        reminders(other).jsonPath("$").isEmpty();
        var status = "/" + id + "/status";
        var path = "/" + id + "/occurrences";
        var due = Map.of("dueDate", "2025-01-31");
        recurring(other, path, key, due).expectStatus().isNotFound();
        var pause = Map.of("paused", true, "version", 1);
        recurring(user, status, key, pause).expectStatus().isNoContent();
        reminders(user).jsonPath("$[0].due").isEqualTo(false).jsonPath("$[0].paused").isEqualTo(true);
        recurring(user, path, key, due).expectStatus().isEqualTo(409);
        recurring(user, status, UUID.randomUUID(), Map.of("paused", false, "version", 2)).expectStatus().isNoContent();
        recurring(user, status, key, pause).expectStatus().isNoContent();
        recurring(user, status, UUID.randomUUID(), pause).expectStatus().isEqualTo(409);
        reminders(user).jsonPath("$[0].due").isEqualTo(true).jsonPath("$[0].nextDate").isEqualTo("2025-01-31");
        balance(user, cash, "100.00");
        var requests = List.of(key, key).stream().map(k -> CompletableFuture.supplyAsync(() ->
                recurring(user, path, k, due).expectStatus().isOk().expectBody(SavedId.class)
                        .returnResult().getResponseBody().id())).toList();
        var movement = requests.getFirst().join();
        assertEquals(movement, requests.getLast().join());
        balance(user, cash, "80.00");
        reminders(user).jsonPath("$[0].nextDate").isEqualTo("2025-02-28");
        recurring(user, path, key, Map.of("dueDate", "2025-02-28")).expectStatus().isEqualTo(409);
        cancel(user, movement, UUID.randomUUID(), 1).expectStatus().isOk();
        recurring(user, path, key, due).expectStatus().isOk();
        recurring(user, path, UUID.randomUUID(), due).expectStatus().isEqualTo(409);
        balance(user, cash, "100.00");
        var race = List.of(UUID.randomUUID(), UUID.randomUUID()).stream().map(k -> CompletableFuture.supplyAsync(() ->
                recurring(user, path, k, Map.of("dueDate", "2025-02-28")).expectBody().returnResult().getStatus().value()))
                .toList();
        assertEquals(List.of(200, 409), race.stream().map(CompletableFuture::join).sorted().toList());
        reminders(user).jsonPath("$[0].nextDate").isEqualTo("2025-03-31");
        balance(user, cash, "80.00");
    }

    @Test
    void scheduledIncomeRejectsInvalidInputsAndFuturePosting() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "0");
        var key = UUID.randomUUID();
        var plan = entry(cash, "INCOME", category(user, "INCOME"), "0.01");
        plan.remove("effectiveDate");
        plan.put("firstDate", "2099-01-01");
        plan.put("frequency", "DAILY");
        recurring(user, "", key, plan).expectStatus().isBadRequest();
        plan.put("frequency", "WEEKLY");
        var id = recurring(user, "", key, plan).expectStatus().isCreated().expectBody(SavedId.class)
                .returnResult().getResponseBody().id();
        reminders(user).jsonPath("$[0].due").isEqualTo(false);
        recurring(user, "/" + id + "/occurrences", key, Map.of("dueDate", "2099-01-01")).expectStatus().isEqualTo(422);
        balance(user, cash, "0.00");
        plan.put("firstDate", "2025-01-01");
        recurring(user, "", key, plan).expectStatus().isEqualTo(409);
        var income = recurring(user, "", UUID.randomUUID(), plan).expectStatus().isCreated().expectBody(SavedId.class)
                .returnResult().getResponseBody().id();
        recurring(user, "/" + income + "/occurrences", key, Map.of("dueDate", "2025-01-01")).expectStatus().isOk();
        balance(user, cash, "0.01");
    }

    record GoalId(UUID id) {}

    private UUID goal(Session user, UUID key, String name) {
        return http.post().uri(API + "/goals").cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(Map.of("name", name, "currency", "COP", "target", "60"))
                .exchange().expectStatus().isCreated().expectBody(GoalId.class).returnResult().getResponseBody().id();
    }

    private WebTestClient.ResponseSpec adjust(Session user, UUID id, UUID key, String kind, String amount) {
        return http.post().uri(API + "/goals/" + id + "/entries").cookie(COOKIE, user.cookie())
                .header(CSRF, user.token()).header(KEY, key.toString())
                .bodyValue(Map.of("kind", kind, "amount", amount, "currency", "COP")).exchange();
    }

    @Test
    void savingsOnlyChangeAvailableFunds() throws Exception {
        var user = login();
        var other = login();
        var cash = account(user, "CASH", "100");
        var create = UUID.randomUUID();
        var id = goal(user, create, "Viaje");
        assertEquals(id, goal(user, create, "Viaje"));
        var key = UUID.randomUUID();
        adjust(user, id, key, "CONTRIBUTE", "30").expectStatus().isNoContent();
        adjust(user, id, key, "CONTRIBUTE", "30.00").expectStatus().isNoContent();
        adjust(user, id, key, "WITHDRAW", "30").expectStatus().isEqualTo(409);
        adjust(user, id, UUID.randomUUID(), "WITHDRAW", "31").expectStatus().isEqualTo(422);
        adjust(other, id, key, "WITHDRAW", "10").expectStatus().isNotFound();
        http.get().uri(API + "/goals").cookie(COOKIE, other.cookie()).exchange().expectBody().jsonPath("$.items").isEmpty();
        http.get().uri(API + "/goals").cookie(COOKIE, user.cookie()).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.reserved").isEqualTo("30.00").jsonPath("$.items[0].progress").isEqualTo("50.00")
                .jsonPath("$.items[0].monthly").doesNotExist();
        dashboard(user).jsonPath("$.available").isEqualTo("70.00").jsonPath("$.netWorth").isEqualTo("100.00");
        adjust(user, id, UUID.randomUUID(), "WITHDRAW", "10").expectStatus().isNoContent();
        dashboard(user).jsonPath("$.available").isEqualTo("80.00").jsonPath("$.netWorth").isEqualTo("100.00")
                .jsonPath("$.reserved").isEqualTo("20.00").jsonPath("$.recent").isEmpty();
        balance(user, cash, "100.00");
    }

    @Test
    void concurrentGoalsCannotReserveTheSameFunds() throws Exception {
        var user = login();
        account(user, "SAVINGS", "100");
        var ids = List.of(goal(user, UUID.randomUUID(), "Uno"), goal(user, UUID.randomUUID(), "Dos"));
        var writes = ids.stream().map(id -> CompletableFuture.supplyAsync(() ->
                adjust(user, id, UUID.randomUUID(), "CONTRIBUTE", "60").expectBody().returnResult().getStatus().value()))
                .toList();
        assertEquals(List.of(204, 422), writes.stream().map(CompletableFuture::join).sorted().toList());
        dashboard(user).jsonPath("$.available").isEqualTo("40.00").jsonPath("$.netWorth").isEqualTo("100.00");
    }

    private UUID category(Session user, String kind) {
        return labels(user, "/categories").stream().filter(c -> c.kind().equals(kind)).findFirst().orElseThrow().id();
    }

    private Map<String, Object> entry(UUID account, String kind, UUID category, String amount) {
        return new java.util.HashMap<>(Map.of("accountId", account, "kind", kind, "amount", amount,
                "currency", "COP", "effectiveDate", "2025-01-12", "description", "Prueba", "categoryId", category));
    }

    private WebTestClient.ResponseSpec post(Session user, UUID key, Map<String, Object> body) {
        return http.post().uri(TX).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(body).exchange();
    }

    private WebTestClient.ResponseSpec correct(Session user, UUID id, UUID key, Map<String, Object> body) {
        return http.patch().uri(TX + "/" + id).cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(body).exchange();
    }

    private WebTestClient.ResponseSpec cancel(Session user, UUID id, UUID key, long version) {
        return http.post().uri(TX + "/" + id + "/void").cookie(COOKIE, user.cookie()).header(CSRF, user.token())
                .header(KEY, key.toString()).bodyValue(Map.of("version", version)).exchange();
    }

    private WebTestClient.ResponseSpec query(Session user, String suffix) {
        return http.get().uri(TX + suffix).cookie(COOKIE, user.cookie()).exchange();
    }

    private void balance(Session user, UUID id, String expected) {
        get(user, "/" + id).expectStatus().isOk().expectBody().jsonPath("$.balance").isEqualTo(expected);
    }

    @Test
    void replaysIncomeAndRejectsInvalidOrForeignWrites() throws Exception {
        var user = login();
        var other = login();
        var cash = account(user, "CASH", "100");
        var category = category(user, "INCOME");
        var body = entry(cash, "INCOME", category, "25.1");
        var key = UUID.randomUUID();
        var first = post(user, key, body).expectStatus().isCreated().expectBody(Posting.class)
                .returnResult().getResponseBody();
        assertEquals("25.10", first.amount());
        body.put("amount", "25.10");
        post(user, key, body).expectStatus().isCreated().expectBody(Posting.class).isEqualTo(first);
        post(other, key, body).expectStatus().isNotFound();
        query(other, "/" + first.id()).expectStatus().isNotFound();
        query(other, "/" + first.id() + "/history").expectStatus().isNotFound();
        query(other, "?accountId=" + cash).expectStatus().isNotFound();
        cancel(other, first.id(), key, 1).expectStatus().isNotFound();
        body.put("amount", "50");
        post(user, key, body).expectStatus().isEqualTo(409);
        for (Object invalid : List.of("-1", "1.001", "1e3", 10)) {
            body.put("amount", invalid);
            post(user, UUID.randomUUID(), body).expectStatus().isBadRequest();
        }
        body.put("amount", "0");
        post(user, UUID.randomUUID(), body).expectStatus().isEqualTo(422);
        body.put("amount", "1");
        body.put("effectiveDate", "9999-12-31");
        post(user, UUID.randomUUID(), body).expectStatus().isEqualTo(422);
        balance(user, cash, "125.10");
        get(user, "").expectBody().jsonPath("$[0].balance").isEqualTo("125.10");
        query(user, "?minAmount=2&maxAmount=1").expectStatus().isBadRequest();
        query(user, "?page=3").expectStatus().isOk().expectBody().jsonPath("$.total").isEqualTo(1)
                .jsonPath("$.items").isEmpty();
    }

    @Test
    void correctsAcrossPeriodsAndVoidsExactlyOnce() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "100");
        var category = category(user, "EXPENSE");
        var body = entry(cash, "EXPENSE", category, "20");
        body.put("notes", "Original");
        var original = post(user, UUID.randomUUID(), body).expectStatus().isCreated()
                .expectBody(Posting.class).returnResult().getResponseBody();
        var id = original.id();
        balance(user, cash, "80.00");
        var key = UUID.randomUUID();
        Map<String, Object> change = Map.of("version", 1, "amount", "15", "currency", "COP", "description", "Cambio",
                "effectiveDate", "2025-02-01", "categoryId", category);
        correct(user, id, key, change).expectStatus().isOk().expectBody().jsonPath("$.version").isEqualTo(2)
                .jsonPath("$.notes").doesNotExist();
        balance(user, cash, "85.00");
        query(user, "?to=2025-01-31").expectStatus().isOk().expectBody().jsonPath("$.total").isEqualTo(0);
        query(user, "?from=2025-02-01&to=2025-02-01&q=CAM&minAmount=15&maxAmount=15&status=POSTED")
                .expectStatus().isOk().expectBody().jsonPath("$.items[0].amount").isEqualTo("15.00");
        patch(user, cash, key, "Archived", true, 1).expectStatus().isOk()
                .expectBody().jsonPath("$.balance").isEqualTo("85.00");
        post(user, UUID.randomUUID(), body).expectStatus().isEqualTo(422);
        cancel(user, id, key, 2).expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("VOIDED");
        cancel(user, id, key, 2).expectStatus().isOk();
        cancel(user, id, UUID.randomUUID(), 3).expectStatus().isEqualTo(409);
        correct(user, id, key, change).expectStatus().isOk().expectBody().jsonPath("$.version").isEqualTo(2);
        var rejected = new java.util.HashMap<>(change);
        rejected.put("version", 3);
        correct(user, id, UUID.randomUUID(), rejected).expectStatus().isEqualTo(409);
        query(user, "/" + id + "/history").expectStatus().isOk().expectBodyList(Posting.class).hasSize(3)
                .contains(original);
        query(user, "?status=POSTED").expectStatus().isOk().expectBody().jsonPath("$.total").isEqualTo(0);
        balance(user, cash, "100.00");
        patch(user, cash, key, "Archived", true, 1).expectStatus().isOk()
                .expectBody().jsonPath("$.balance").isEqualTo("85.00");
    }

    @Test
    void serializesIndependentExpensesAndCompetingCorrections() throws Exception {
        var user = login();
        var cash = account(user, "CASH", "100");
        var category = category(user, "EXPENSE");
        var requests = List.of("10", "15").stream().map(value -> CompletableFuture.supplyAsync(() ->
                post(user, UUID.randomUUID(), entry(cash, "EXPENSE", category, value)).expectStatus().isCreated()
                        .expectBody(Posting.class).returnResult().getResponseBody())).toList();
        var rows = requests.stream().map(CompletableFuture::join).toList();
        balance(user, cash, "75.00");
        var edits = List.of("A", "B").stream().map(name -> CompletableFuture.supplyAsync(() ->
                correct(user, rows.getFirst().id(), UUID.randomUUID(), Map.of("version", 1, "amount", "15",
                        "currency", "COP", "description", name, "effectiveDate", "2025-01-12", "categoryId", category))
                        .expectBody().returnResult().getStatus().value())).toList();
        assertEquals(List.of(200, 409), edits.stream().map(CompletableFuture::join).sorted().toList());
        balance(user, cash, "70.00");
        var card = account(user, "CREDIT_CARD", "0");
        post(user, UUID.randomUUID(), entry(card, "EXPENSE", category, "20")).expectStatus().isCreated();
        post(user, UUID.randomUUID(), entry(card, "INCOME", category(user, "INCOME"), "1")).expectStatus().isEqualTo(422);
        balance(user, card, "-20.00");
    }

    @Test
    void rollsBackInvalidLinksAndKeepsEqualExpensesDistinct() throws Exception {
        var user = login();
        var other = login();
        var cash = account(user, "CASH", "100");
        var category = category(user, "EXPENSE");
        var key = UUID.randomUUID();
        var body = entry(cash, "EXPENSE", category, "10");
        var foreign = add(other, "/tags", key, Map.of("name", "Tag", "icon", "T", "color", "#123456"))
                .expectStatus().isCreated().expectBody(Label.class).returnResult().getResponseBody();
        body.put("tagIds", List.of(foreign.id()));
        post(user, key, body).expectStatus().isNotFound();
        query(user, "?tagId=" + foreign.id()).expectStatus().isNotFound();
        body.remove("tagIds");
        body.put("categoryId", category(user, "INCOME"));
        post(user, key, body).expectStatus().isNotFound();
        body.put("categoryId", category);
        query(user, "").expectStatus().isOk().expectBody().jsonPath("$.total").isEqualTo(0);
        balance(user, cash, "100.00");
        post(user, key, body).expectStatus().isCreated();
        post(user, UUID.randomUUID(), body).expectStatus().isCreated();
        post(user, UUID.randomUUID(), body).expectStatus().isCreated();
        balance(user, cash, "70.00");
        String filters = "?accountId=" + cash + "&categoryId=" + category + "&sort=effectiveDate,asc&size=2&page=";
        var first = query(user, filters + "0").expectStatus().isOk().expectBody(Results.class)
                .returnResult().getResponseBody();
        var second = query(user, filters + "1").expectStatus().isOk().expectBody(Results.class)
                .returnResult().getResponseBody();
        assertEquals(3, first.total());
        assertEquals(2, first.items().size());
        assertEquals(1, second.items().size());
        var ids = java.util.stream.Stream.concat(first.items().stream(), second.items().stream())
                .map(row -> row.id().toString()).toList();
        assertEquals(ids.stream().distinct().sorted().toList(), ids);
        var full = account(user, "SAVINGS", "99999999999999999.99");
        post(user, UUID.randomUUID(), entry(full, "INCOME", category(user, "INCOME"), "0.01"))
                .expectStatus().isEqualTo(422).expectBody().jsonPath("$.code").isEqualTo("BALANCE_LIMIT");
        balance(user, full, "99999999999999999.99");
    }

    record Results(List<Posting> items, long total, int page, int size) {}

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
