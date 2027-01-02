package com.capitalunknown.api;

import com.capitalunknown.usecase.movement.ExchangeService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.security.Principal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static com.capitalunknown.api.RequestFields.badRequest;
import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;

@RestController
@RequestMapping("/api/v1/exchange")
public class CsvController {
    public record FileInput(JsonNode csv) {
        @Override
        public String toString() {
            return "FileInput[redacted]";
        }
    }

    public record Confirmation(JsonNode csv, JsonNode fingerprint, JsonNode selected) {
        @Override
        public String toString() {
            return "Confirmation[redacted]";
        }
    }

    public record Line(int row, List<String> fields, String error, boolean duplicate) {
        @Override
        public String toString() {
            return "Line[redacted]";
        }
    }

    public record Preview(String fingerprint, List<Line> rows) {
        @Override
        public String toString() {
            return "Preview[redacted]";
        }
    }

    private final ExchangeService service;

    public CsvController(ExchangeService service) {
        this.service = service;
    }

    @GetMapping(value = "/template", produces = "text/csv;charset=UTF-8")
    ResponseEntity<Flux<String>> template() {
        return download("plantilla", Flux.just(CsvFile.TEMPLATE));
    }

    @GetMapping(value = "/export", produces = "text/csv;charset=UTF-8")
    ResponseEntity<Flux<String>> export(Principal user) {
        var lines = service.exchange().export(owner(user)).map(CsvFile::line).startWith(CsvFile.TEMPLATE);
        return download("movimientos", lines);
    }

    private ResponseEntity<Flux<String>> download(String name, Flux<String> lines) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + name + ".csv")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(lines);
    }

    @PostMapping("/preview")
    Mono<Preview> preview(Principal user, @RequestBody FileInput input) {
        var source = CsvFile.parse(text(input.csv()));
        return service.preview(owner(user), source).map(result -> new Preview(result.fingerprint(),
                result.rows().stream().map(row -> new Line(row.row(), source.rows().get(row.row() - 2),
                        row.error(), row.duplicate())).toList()));
    }

    @PostMapping("/import")
    Mono<Map<String, Integer>> confirm(Principal user, @RequestHeader("Idempotency-Key") String key,
                                       @RequestBody Confirmation input) {
        var selection = input.selected();
        var fingerprint = text(input.fingerprint());
        if (selection == null || !selection.isArray() || selection.size() > 100 || !fingerprint.matches("[a-f0-9]{64}")) {
            throw badRequest();
        }
        var rows = new HashSet<Integer>();
        for (var row : selection) {
            if (!row.isIntegralNumber() || !row.canConvertToInt() || !rows.add(row.intValue())) {
                throw badRequest();
            }
        }
        return service.confirm(owner(user), uuid(key), CsvFile.parse(text(input.csv())), fingerprint, rows)
                .map(count -> Map.of("imported", count));
    }
}
