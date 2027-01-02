package com.capitalunknown.api.config;

import com.capitalunknown.api.Handler;
import com.capitalunknown.api.RouterRest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.reactive.server.WebTestClient;

@ContextConfiguration(classes = {RouterRest.class, Handler.class})
@WebFluxTest
@Import({CorsConfig.class, SecurityHeadersConfig.class})
class ConfigTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void sameOriginRequestsShouldIncludeSecurityHeaders() {
        webTestClient.get()
                .uri("/api/usecase/path")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Content-Security-Policy",
                        "default-src 'self'; frame-ancestors 'self'; form-action 'self'")
                .expectHeader().valueEquals("Strict-Transport-Security", "max-age=31536000; includeSubDomains; preload")
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectHeader().doesNotExist("Server")
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectHeader().valueEquals("Pragma", "no-cache")
                .expectHeader().valueEquals("Referrer-Policy", "no-referrer");
    }

    @Test
    void crossOriginRequestsShouldBeRejected() {
        webTestClient.get()
                .uri("/api/usecase/path")
                .header("Origin", "https://other.example")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectHeader().doesNotExist("Access-Control-Allow-Origin");
    }

    @Test
    void filterRejectsForeignOriginsBeforeAnyRouteIsMatched() {
        var client = WebTestClient.bindToWebHandler(exchange -> exchange.getResponse().setComplete())
                .webFilter(new CorsConfig().corsWebFilter())
                .build();

        client.get().uri("https://app.example/unmapped")
                .header("Origin", "https://other.example")
                .exchange()
                .expectStatus().isForbidden();
        client.get().uri("https://app.example/unmapped")
                .header("Origin", "https://app.example")
                .exchange()
                .expectStatus().isOk();
    }
}
