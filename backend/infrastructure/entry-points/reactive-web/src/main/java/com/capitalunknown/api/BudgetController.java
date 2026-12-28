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

    public record Input(JsonNode month, JsonNode targetId, JsonNode limit, JsonNode currency, JsonNode version, JsonNode threshold) {}
    public record View(String month, UUID targetId, String kind, String limit, String currency, long version, int threshold) {}

    @GetMapping
    Flux<java.util.Map<String, Object>> list(Principal user, @RequestParam("month") String month) {
        return budgets.list(owner(user), parse(month)).map(this::progress);
    }

    private java.util.Map<String, Object> progress(Budget.Progress p) {
        var b = view(p.budget());
        var result = new java.util.LinkedHashMap<String, Object>();
        result.put("month", b.month());
        result.put("targetId", b.targetId());
        result.put("kind", b.kind());
        result.put("limit", b.limit());
        result.put("currency", b.currency());
        result.put("version", b.version());
        result.put("threshold", b.threshold());
        result.put("spent", p.spent().setScale(2).toPlainString());
        result.put("remaining", p.remaining().setScale(2).toPlainString());
        result.put("percent", p.percent().toPlainString());
        result.put("status", p.status());
        result.put("previous", p.previous().setScale(2).toPlainString());
        result.put("change", p.spent().subtract(p.previous()).setScale(2).toPlainString());
        return result;
    }

    @PutMapping
    Mono<View> save(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody Input body) {
        String amount = text(body.limit());
        var version = body.version();
        var threshold = body.threshold();
        if (threshold != null && (!threshold.isIntegralNumber() || !threshold.canConvertToInt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!"COP".equals(text(body.currency())) || !amount.matches("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?")
                || version == null || !version.isIntegralNumber() || !version.canConvertToLong() || version.longValue() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var change = new Budget.Change(parse(text(body.month())), uuid(text(body.targetId())),
                new BigDecimal(amount), version.longValue(), threshold == null ? 80 : threshold.intValue());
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
                budget.limit().toPlainString(), "COP", budget.version(), budget.threshold());
    }
}
