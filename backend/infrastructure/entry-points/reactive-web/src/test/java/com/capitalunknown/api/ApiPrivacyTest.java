package com.capitalunknown.api;

import com.capitalunknown.model.owner.Owner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import tools.jackson.databind.node.StringNode;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(OutputCaptureExtension.class)
class ApiPrivacyTest {
    private static final String MARKER = "private-" + UUID.randomUUID();

    @RestController
    static class FailingController {
        @GetMapping("/storage")
        Mono<String> storage() {
            return Mono.error(new DataAccessResourceFailureException(MARKER));
        }

        @GetMapping("/unexpected")
        Mono<String> unexpected() {
            return Mono.error(new IllegalStateException(MARKER));
        }
    }

    @Test
    void onlyPublishesStableFailureFields(CapturedOutput logs) {
        var client = WebTestClient.bindToController(new FailingController())
                .controllerAdvice(new ApiErrors()).build();
        client.get().uri("/storage").exchange().expectStatus().isEqualTo(503)
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody(Map.class).isEqualTo(Map.of("type", "about:blank", "title", "Service Unavailable",
                        "status", 503, "code", "UNAVAILABLE"));
        client.get().uri("/unexpected").exchange().expectStatus().isEqualTo(500)
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody(Map.class).isEqualTo(Map.of("type", "about:blank", "title", "Internal Server Error",
                        "status", 500, "code", "INTERNAL_SERVER_ERROR"));
        String output = logs.getAll();
        assertTrue(output.contains("API failure status=503 code=UNAVAILABLE"));
        assertTrue(output.contains("API failure status=500 code=INTERNAL_SERVER_ERROR"));
        assertFalse(output.contains(MARKER));
    }

    @Test
    void diagnosticRepresentationsOmitPersonalFields() {
        var value = StringNode.valueOf(MARKER);
        var line = new CsvController.Line(2, List.of(MARKER), null, false);
        var records = List.of(new Owner(UUID.randomUUID(), MARKER, MARKER, "COP", "America/Bogota"),
                new CsvController.FileInput(value), new CsvController.Confirmation(value, value, value),
                line, new CsvController.Preview(MARKER, List.of(line)),
                new MovementController.Entry(value, value, value, value, value, value, value, value, value),
                new MovementController.Correction(value, value, value, value, value, value, value, value),
                new MovementController.Transfer(value, value, value, value, value, value, value));
        for (var record : records) {
            assertFalse(record.toString().contains(MARKER));
        }
    }
}
