package com.capitalunknown.model.recurring;

import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.MovementFailure;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.capitalunknown.model.recurring.Series.Frequency.EVERY_15_DAYS;
import static com.capitalunknown.model.recurring.Series.Frequency.MONTHLY;
import static com.capitalunknown.model.recurring.Series.Frequency.WEEKLY;
import static com.capitalunknown.model.recurring.Series.Frequency.YEARLY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SeriesTest {
    private Series series(String first, Series.Frequency frequency, int confirmed) {
        var template = new Movement.Details(BigDecimal.ONE, LocalDate.parse(first), "Plan", null, UUID.randomUUID(), List.of());
        var plan = new Series.Plan(UUID.randomUUID(), Item.Kind.EXPENSE, frequency, template);
        return new Series(UUID.randomUUID(), plan, false, 1, confirmed);
    }

    @Test
    void anchorSurvivesShortMonthsAndLeapYears() {
        assertEquals("2027-02-28", series("2027-01-31", MONTHLY, 1).nextDate().toString());
        assertEquals("2027-03-31", series("2027-01-31", MONTHLY, 2).nextDate().toString());
        assertEquals("2025-02-28", series("2024-02-29", YEARLY, 1).nextDate().toString());
        assertEquals("2028-02-29", series("2024-02-29", YEARLY, 4).nextDate().toString());
    }

    @Test
    void fixedIntervalsDoNotAllowSkipping() {
        var fortnight = series("2027-01-31", EVERY_15_DAYS, 2);
        assertEquals(LocalDate.of(2027, 3, 2), fortnight.nextDate());
        assertThrows(MovementFailure.class, () -> fortnight.occurrence(LocalDate.of(2027, 3, 17)));
        var week = series("2027-01-31", WEEKLY, 1);
        assertEquals(LocalDate.of(2027, 2, 7), week.occurrence(week.nextDate()).effectiveDate());
    }
}
