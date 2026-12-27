package com.capitalunknown.api;

import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.Search;
import com.capitalunknown.usecase.movement.MovementUseCases;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;

@RestController
@RequestMapping("/api/v1")
public class MovementController {
    private final MovementUseCases movements;

    public MovementController(MovementUseCases movements) {
        this.movements = movements;
    }

    public record Entry(JsonNode accountId, JsonNode kind, JsonNode amount, JsonNode currency, JsonNode effectiveDate,
                        JsonNode description, JsonNode categoryId, JsonNode tagIds, JsonNode notes) {}
    public record Correction(JsonNode version, JsonNode amount, JsonNode currency, JsonNode effectiveDate,
                             JsonNode description, JsonNode categoryId, JsonNode tagIds, JsonNode notes) {}
    public record Cancellation(JsonNode version) {}
    public record Page(List<Map<String, Object>> items, int page, int size, long total) {}

    public record Transfer(JsonNode accountId, JsonNode destinationId, JsonNode amount, JsonNode currency,
                           JsonNode effectiveDate, JsonNode description, JsonNode notes) {}

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    Mono<Map<String, Object>> transfer(Principal user, @RequestHeader("Idempotency-Key") String key,
                                       @RequestBody Transfer body) {
        if (!"COP".equals(text(body.currency()))) {
            throw badRequest();
        }
        var fields = new Movement.Details(decimal(text(body.amount())), date(text(body.effectiveDate())),
                text(body.description()), body.notes() == null ? null : text(body.notes()), null, List.of(),
                uuid(text(body.destinationId())));
        return movements.transfer(owner(user), uuid(key), uuid(text(body.accountId())), fields).map(this::view);
    }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    Mono<Map<String, Object>> record(Principal user, @RequestHeader("Idempotency-Key") String key,
                                     @RequestBody Entry body) {
        var kind = switch (text(body.kind())) {
            case "INCOME" -> Item.Kind.INCOME;
            case "EXPENSE" -> Item.Kind.EXPENSE;
            default -> throw badRequest();
        };
        var details = details(body.amount(), body.currency(), body.effectiveDate(), body.description(),
                body.categoryId(), body.tagIds(), body.notes());
        return movements.record(owner(user), uuid(key), uuid(text(body.accountId())), kind, details).map(this::view);
    }

    @PatchMapping("/transactions/{id}")
    Mono<Map<String, Object>> correct(Principal user, @PathVariable("id") String id,
                                      @RequestHeader("Idempotency-Key") String key, @RequestBody Correction body) {
        var details = details(body.amount(), body.currency(), body.effectiveDate(), body.description(),
                body.categoryId(), body.tagIds(), body.notes());
        return movements.revise(owner(user), uuid(key), uuid(id), version(body.version()), details).map(this::view);
    }

    @PostMapping("/transactions/{id}/void")
    Mono<Map<String, Object>> cancel(Principal user, @PathVariable("id") String id,
                                     @RequestHeader("Idempotency-Key") String key, @RequestBody Cancellation body) {
        return movements.revise(owner(user), uuid(key), uuid(id), version(body.version()), null).map(this::view);
    }

    @GetMapping("/transactions/{id}")
    Mono<Map<String, Object>> get(Principal user, @PathVariable("id") String id) {
        return movements.get(owner(user), uuid(id)).map(this::view);
    }

    @GetMapping("/transactions/{id}/history")
    Flux<Map<String, Object>> history(Principal user, @PathVariable("id") String id) {
        return movements.history(owner(user), uuid(id)).map(this::view);
    }

    @GetMapping("/transactions")
    Mono<Page> list(Principal user, @RequestParam MultiValueMap<String, String> params) {
        var filter = filter(params);
        return movements.search(owner(user), filter).map(result -> new Page(result.items().stream()
                .map(this::view).toList(), filter.page(), filter.size(), result.total()));
    }

    private Search filter(MultiValueMap<String, String> params) {
        String order = params.getFirst("sort");
        if (order != null && !List.of("effectiveDate,desc", "effectiveDate,asc").contains(order)) {
            throw badRequest();
        }
        try {
            return new Search(params.containsKey("accountId") ? uuid(params.getFirst("accountId")) : null,
                    params.containsKey("categoryId") ? uuid(params.getFirst("categoryId")) : null,
                    params.getOrDefault("tagId", List.of()).stream().map(RequestFields::uuid).toList(),
                    params.getFirst("q"), date(params.getFirst("from")), date(params.getFirst("to")),
                    decimal(params.getFirst("minAmount")), decimal(params.getFirst("maxAmount")),
                    params.containsKey("status") ? Movement.Status.valueOf(params.getFirst("status")) : null,
                    params.containsKey("page") ? Integer.parseInt(params.getFirst("page")) : 0,
                    params.containsKey("size") ? Integer.parseInt(params.getFirst("size")) : 20,
                    "effectiveDate,asc".equals(order));
        } catch (IllegalArgumentException ex) {
            throw badRequest();
        }
    }

    private Movement.Details details(JsonNode amount, JsonNode currency, JsonNode date, JsonNode description,
                                     JsonNode category, JsonNode tags, JsonNode notes) {
        if (!"COP".equals(text(currency)) || (tags != null && !tags.isArray())) {
            throw badRequest();
        }
        List<UUID> ids = tags == null ? List.of() : tags.valueStream().map(tag -> uuid(text(tag))).toList();
        return new Movement.Details(decimal(text(amount)), date(text(date)), text(description),
                notes == null ? null : text(notes), uuid(text(category)), ids);
    }

    private long version(JsonNode value) {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 1) {
            throw badRequest();
        }
        return value.longValue();
    }

    private LocalDate date(String value) {
        if (value == null) {
            return null;
        }
        try {
            if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || value.startsWith("0000")) {
                throw badRequest();
            }
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw badRequest();
        }
    }

    private BigDecimal decimal(String value) {
        if (value == null) {
            return null;
        }
        if (!value.matches("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?")) {
            throw badRequest();
        }
        return new BigDecimal(value);
    }

    private ResponseStatusException badRequest() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private Map<String, Object> view(Movement movement) {
        Map<String, Object> response = new LinkedHashMap<>();
        var fields = movement.details();
        response.put("id", movement.id());
        response.put("accountId", movement.accountId());
        response.put("kind", movement.kind());
        response.put("amount", fields.amount().toPlainString());
        response.put("currency", "COP");
        response.put("effectiveDate", fields.effectiveDate());
        response.put("description", fields.description());
        if (fields.destinationId() != null) {
            response.put("destinationId", fields.destinationId());
        } else {
            response.put("categoryId", fields.categoryId());
        }
        response.put("tagIds", fields.tagIds());
        if (fields.notes() != null) {
            response.put("notes", fields.notes());
        }
        response.put("version", movement.version());
        response.put("status", movement.status());
        response.put("createdAt", movement.createdAt());
        response.put("updatedAt", movement.updatedAt());
        return response;
    }
}
