package com.capitalunknown.model.report;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportTest {
    @Test
    void fillsGapsAndRoundsOnlyFinalShares() {
        var first = YearMonth.of(2025, 1);
        var totals = new Report.Totals(BigDecimal.ZERO, new BigDecimal("32.00"));
        var group = new Report.Group("Test", new BigDecimal("0.04"));
        var ledger = new Report.Ledger(Map.of(first, totals), List.of(group), List.of());
        var result = Report.summarize(first, first.plusMonths(1), first.minusMonths(2), ledger);
        assertEquals(new BigDecimal("-32.00"), result.current().balance());
        assertEquals(Report.Totals.ZERO, result.months().getLast().totals());
        assertEquals(new BigDecimal("0.12"), group.share(result.current().expenses()));
    }
}
