package com.capitalunknown.api;

import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.recurring.Series;
import com.capitalunknown.usecase.movement.RecurringService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.capitalunknown.api.RequestFields.badRequest;
import static com.capitalunknown.api.RequestFields.date;
import static com.capitalunknown.api.RequestFields.decimal;
import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;
import static com.capitalunknown.api.RequestFields.version;

@RestController
@RequestMapping("/api/v1/recurring")
public class RecurringController {
    public record Input(JsonNode accountId, JsonNode kind, JsonNode categoryId, JsonNode description,
                        JsonNode amount, JsonNode currency, JsonNode firstDate, JsonNode frequency) {}
    public record Status(JsonNode paused, JsonNode version) {}
    public record Confirmation(JsonNode dueDate) {}
    public record View(UUID id, UUID accountId, Item.Kind kind, UUID categoryId, String description,
                       String amount, String currency, LocalDate firstDate, Series.Frequency frequency,
                       LocalDate nextDate, boolean due, boolean paused, long version) {}

    private final RecurringService recurring;

    public RecurringController(RecurringService recurring) {
        this.recurring = recurring;
    }

    @GetMapping
    Flux<View> list(Principal user) {
        return recurring.list(owner(user)).map(reminder -> {
            var s = reminder.series();
            var plan = s.plan();
            var fields = plan.template();
            return new View(s.id(), plan.accountId(), plan.kind(), fields.categoryId(), fields.description(),
                    fields.amount().toPlainString(), "COP", fields.effectiveDate(), plan.frequency(),
                    s.nextDate(), reminder.due(), s.paused(), s.version());
        });
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Mono<Map<String, UUID>> create(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody Input body) {
        if (!"COP".equals(text(body.currency()))) {
            throw badRequest();
        }
        try {
            var fields = new Movement.Details(decimal(text(body.amount())), date(text(body.firstDate())),
                    text(body.description()), null, uuid(text(body.categoryId())), List.of());
            var plan = new Series.Plan(uuid(text(body.accountId())), Item.Kind.valueOf(text(body.kind())),
                    Series.Frequency.valueOf(text(body.frequency())), fields);
            return recurring.create(owner(user), uuid(key), plan).map(id -> Map.of("id", id));
        } catch (IllegalArgumentException invalid) {
            throw badRequest();
        }
    }

    @PostMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    Mono<Void> status(Principal user, @PathVariable("id") String id, @RequestHeader("Idempotency-Key") String key,
                      @RequestBody Status body) {
        if (body.paused() == null || !body.paused().isBoolean()) {
            throw badRequest();
        }
        return recurring.setPaused(owner(user), uuid(key), uuid(id), version(body.version()), body.paused().booleanValue());
    }

    @PostMapping("/{id}/occurrences")
    Mono<Map<String, UUID>> confirm(Principal user, @PathVariable("id") String id,
                                    @RequestHeader("Idempotency-Key") String key, @RequestBody Confirmation body) {
        return recurring.confirm(owner(user), uuid(key), uuid(id), date(text(body.dueDate())))
                .map(movement -> Map.of("id", movement));
    }
}
