package com.capitalunknown.api;

import com.capitalunknown.model.goal.Goal;
import com.capitalunknown.usecase.goal.GoalService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;

@RestController
@RequestMapping("/api/v1/goals")
public class GoalController {
    private final GoalService goals;

    public GoalController(GoalService goals) {
        this.goals = goals;
    }

    public record Plan(JsonNode name, JsonNode description, JsonNode target, JsonNode currency, JsonNode dueDate) {}
    public record Entry(JsonNode kind, JsonNode amount, JsonNode currency) {}

    @GetMapping
    Mono<Map<String, Object>> list(Principal user) {
        return goals.list(owner(user)).map(r -> Map.of("available", decimal(r.available()),
                "reserved", decimal(r.reserved()), "currency", "COP",
                "items", r.goals().stream().map(g -> view(g, r.today())).toList()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Mono<Map<String, UUID>> create(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody Plan body) {
        var plan = new Goal.Plan(text(body.name()), body.description() == null ? "" : text(body.description()),
                amount(body.target(), body.currency()), body.dueDate() == null ? null : date(text(body.dueDate())));
        return goals.create(owner(user), uuid(key), plan).map(id -> Map.of("id", id));
    }

    @PostMapping("/{id}/entries")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    Mono<Void> adjust(Principal user, @PathVariable("id") String id, @RequestHeader("Idempotency-Key") String key,
                      @RequestBody Entry body) {
        boolean withdraw = switch (text(body.kind())) {
            case "WITHDRAW" -> true;
            case "CONTRIBUTE" -> false;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        };
        return goals.adjust(owner(user), uuid(id), uuid(key), amount(body.amount(), body.currency()), withdraw);
    }

    private BigDecimal amount(JsonNode value, JsonNode currency) {
        var amount = text(value);
        if (!"COP".equals(text(currency)) || !amount.matches("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return new BigDecimal(amount);
    }

    private LocalDate date(String value) {
        try {
            if (value.length() != 10 || value.startsWith("0000")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
            return LocalDate.parse(value);
        } catch (DateTimeParseException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private String decimal(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }

    private Map<String, Object> view(Goal goal, LocalDate today) {
        var result = new LinkedHashMap<String, Object>();
        result.put("id", goal.id());
        result.put("name", goal.plan().name());
        result.put("description", goal.plan().description());
        result.put("target", decimal(goal.plan().target()));
        result.put("reserved", decimal(goal.reserved()));
        result.put("status", goal.status(today));
        result.put("progress", decimal(goal.progress()));
        if (goal.plan().dueDate() != null) {
            result.put("dueDate", goal.plan().dueDate());
        }
        goal.monthly(today).ifPresent(value -> result.put("monthly", decimal(value)));
        return result;
    }
}
