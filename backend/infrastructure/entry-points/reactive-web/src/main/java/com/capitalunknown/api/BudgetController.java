package com.capitalunknown.api;

import com.capitalunknown.model.budget.Budget;
import com.capitalunknown.usecase.budget.BudgetService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.UUID;

import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {
    private final BudgetService budgets;

    public BudgetController(BudgetService budgets) {
        this.budgets = budgets;
    }

    public record Input(JsonNode month, JsonNode targetId, JsonNode limit, JsonNode currency, JsonNode version) {}
    public record View(String month, UUID targetId, String kind, String limit, String currency, long version) {}

    @GetMapping
    Flux<View> list(Principal user, @RequestParam("month") String month) {
        return budgets.list(owner(user), parse(month)).map(this::view);
    }

    @PutMapping
    Mono<View> save(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody Input body) {
        String amount = text(body.limit());
        var version = body.version();
        if (!"COP".equals(text(body.currency())) || !amount.matches("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?")
                || version == null || !version.isIntegralNumber() || !version.canConvertToLong() || version.longValue() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var change = new Budget.Change(parse(text(body.month())), uuid(text(body.targetId())),
                new BigDecimal(amount), version.longValue());
        return budgets.save(owner(user), uuid(key), change).map(this::view);
    }

    private YearMonth parse(String value) {
        if (!value.matches("[0-9]{4}-[0-9]{2}") || value.startsWith("0000")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private View view(Budget budget) {
        return new View(budget.month().toString(), budget.targetId(), budget.kind().name(),
                budget.limit().toPlainString(), "COP", budget.version());
    }
}
