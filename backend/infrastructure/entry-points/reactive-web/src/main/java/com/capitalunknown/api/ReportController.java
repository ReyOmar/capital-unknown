package com.capitalunknown.api;

import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.report.Report;
import com.capitalunknown.usecase.report.ReportQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@RestController
public class ReportController {
    private final ReportQuery reports;

    public ReportController(ReportQuery reports) {
        this.reports = reports;
    }

    @GetMapping("/api/v1/reports")
    Mono<Map<String, Object>> report(Principal user, @RequestParam("from") String from,
                                     @RequestParam("to") String to) {
        return reports.compare(RequestFields.owner(user), month(from), month(to)).map(this::view);
    }

    private YearMonth month(String value) {
        try {
            if (value.length() == 7) {
                return YearMonth.parse(value);
            }
        } catch (DateTimeParseException invalid) {
            throw new MovementFailure(MovementFailure.Reason.INVALID_FILTER);
        }
        throw new MovementFailure(MovementFailure.Reason.INVALID_FILTER);
    }

    private String decimal(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }

    private Map<String, String> totals(Report.Totals values) {
        return Map.of("income", decimal(values.income()), "expenses", decimal(values.expenses()),
                "balance", decimal(values.balance()));
    }

    private List<Map<String, String>> groups(List<Report.Group> groups, BigDecimal expenses) {
        return groups.stream().map(g -> Map.of("name", g.name(), "amount", decimal(g.amount()),
                "share", decimal(g.share(expenses)))).toList();
    }

    private Map<String, Object> view(Report report) {
        var now = report.current();
        var before = report.previous();
        var change = new Report.Totals(now.income().subtract(before.income()), now.expenses().subtract(before.expenses()));
        return Map.of("from", report.from().toString(), "to", report.to().toString(),
                "previousFrom", report.previousFrom().toString(), "previousTo", report.from().minusMonths(1).toString(),
                "current", totals(now), "previous", totals(before), "change", totals(change),
                "months", report.months().stream().map(m -> Map.of("period", m.period().toString(),
                        "totals", totals(m.totals()))).toList(),
                "categories", groups(report.categories(), now.expenses()), "tags", groups(report.tags(), now.expenses()));
    }
}
