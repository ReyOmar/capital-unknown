package com.capitalunknown.model.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record Report(YearMonth from, YearMonth to, YearMonth previousFrom, Totals current, Totals previous,
                     List<Month> months, List<Group> categories, List<Group> tags) {
    public record Totals(BigDecimal income, BigDecimal expenses) {
        public static final Totals ZERO = new Totals(BigDecimal.ZERO, BigDecimal.ZERO);

        public BigDecimal balance() {
            return income.subtract(expenses);
        }

        public Totals add(Totals other) {
            return new Totals(income.add(other.income), expenses.add(other.expenses));
        }
    }

    public record Month(YearMonth period, Totals totals) {}
    public record Group(String name, BigDecimal amount) {
        public BigDecimal share(BigDecimal expenses) {
            return amount.movePointRight(2).divide(expenses, 2, RoundingMode.HALF_EVEN);
        }
    }

    public record Ledger(Map<YearMonth, Totals> totals, List<Group> categories, List<Group> tags) {}

    public static Report summarize(YearMonth from, YearMonth to, YearMonth prior, Ledger ledger) {
        var months = new ArrayList<Month>();
        var current = Totals.ZERO;
        var previous = Totals.ZERO;
        for (var month = prior; !month.isAfter(to); month = month.plusMonths(1)) {
            var totals = ledger.totals().getOrDefault(month, Totals.ZERO);
            if (month.isBefore(from)) {
                previous = previous.add(totals);
            } else {
                current = current.add(totals);
                months.add(new Month(month, totals));
            }
        }
        return new Report(from, to, prior, current, previous, List.copyOf(months),
                List.copyOf(ledger.categories()), List.copyOf(ledger.tags()));
    }
}
