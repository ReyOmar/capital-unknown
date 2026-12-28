package com.capitalunknown.api;

import com.capitalunknown.model.dashboard.Dashboard;
import com.capitalunknown.usecase.dashboard.DashboardQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class DashboardController {
    private final DashboardQuery query;

    public DashboardController(DashboardQuery query) {
        this.query = query;
    }

    @GetMapping("/api/v1/dashboard")
    Mono<Map<String, Object>> dashboard(Principal user) {
        return query.current(RequestFields.owner(user)).map(this::view);
    }

    private String decimal(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }

    private Map<String, Object> view(Dashboard summary) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("month", YearMonth.from(summary.month()).toString());
        body.put("currency", "COP");
        body.put("netWorth", decimal(summary.netWorth()));
        body.put("available", decimal(summary.available()));
        body.put("reserved", decimal(summary.reserved()));
        body.put("income", decimal(summary.income()));
        body.put("expenses", decimal(summary.expenses()));
        body.put("balance", decimal(summary.balance()));
        summary.savingsRate().ifPresent(rate -> body.put("savingsRate", decimal(rate)));
        body.put("accounts", summary.accounts().stream().map(a -> Map.of("id", a.id(), "name", a.name(),
                "kind", a.kind(), "archived", a.archived(), "balance", decimal(a.balance()))).toList());
        body.put("recent", summary.recent().stream().map(this::recent).toList());
        return body;
    }

    private Map<String, Object> recent(Dashboard.Recent row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", row.id());
        item.put("kind", row.kind());
        item.put("effectiveDate", row.effectiveDate());
        item.put("description", row.description());
        item.put("amount", decimal(row.amount()));
        item.put("source", row.source());
        if (row.destination() != null) {
            item.put("destination", row.destination());
        }
        return item;
    }
}
