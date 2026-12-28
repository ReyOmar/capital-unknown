package com.capitalunknown.model.goal;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoalTest {
    private final LocalDate today = LocalDate.of(2026, 12, 31);

    private Goal goal(LocalDate date, String reserved) {
        return new Goal(UUID.randomUUID(), new Goal.Plan("Viaje", "", new BigDecimal("60"), date),
                new BigDecimal(reserved));
    }

    @Test
    void projectsAcrossYearBoundaryAndOmitsExpiredOrUndatedEstimates() {
        var active = goal(today.plusDays(1), "30");
        assertEquals(new BigDecimal("15.00"), active.monthly(today).orElseThrow());
        assertEquals(new BigDecimal("50.00"), active.progress());
        assertEquals("ACTIVE", active.status(today));
        assertEquals("OVERDUE", active.status(today.plusDays(2)));
        assertTrue(active.monthly(today.plusDays(2)).isEmpty());
        assertTrue(goal(null, "0").monthly(today).isEmpty());
        assertEquals("REACHED", goal(today, "60").status(today));
        assertEquals(new BigDecimal("0.00"), goal(today, "61").monthly(today).orElseThrow());
    }

    @Test
    void permitsReleasingSavingsEvenWithNegativeLiquidity() {
        var saved = goal(null, "30");
        saved.validate(new BigDecimal("-30"), BigDecimal.TEN.negate());
        assertThrows(Goal.Failure.class, () -> saved.validate(BigDecimal.ONE, BigDecimal.ZERO));
        assertThrows(Goal.Failure.class, () -> saved.validate(new BigDecimal("-31"), BigDecimal.TEN));
        assertThrows(Goal.Failure.class, () -> Goal.positive(BigDecimal.ZERO));
    }
}
