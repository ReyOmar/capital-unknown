package com.capitalunknown.model.dashboard;

import com.capitalunknown.model.account.Account;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardTest {
    private Dashboard.Position position(Account.Kind kind, boolean archived, String amount) {
        return new Dashboard.Position(UUID.randomUUID(), "Test", kind, archived, new BigDecimal(amount));
    }

    @Test
    void separatesNegativeLiquidityFromAllSignedBalances() {
        var positions = List.of(position(Account.Kind.CASH, false, "-10.01"),
                position(Account.Kind.CREDIT_CARD, false, "-40.00"), position(Account.Kind.OTHER, false, "70.00"),
                position(Account.Kind.SAVINGS, true, "100.00"), position(Account.Kind.WALLET, false, "0.01"));
        var result = new Dashboard(LocalDate.of(2026, 1, 1), BigDecimal.ZERO, BigDecimal.TEN, positions, List.of());
        assertEquals(new BigDecimal("-10.00"), result.available());
        assertEquals(new BigDecimal("120.00"), result.netWorth());
        assertTrue(result.savingsRate().isEmpty());
    }

    @Test
    void roundsOnlyFinalRateAndAllowsNegativeSavings() {
        var first = LocalDate.of(2026, 1, 1);
        var low = new Dashboard(first, new BigDecimal("32"), new BigDecimal("31.96"), List.of(), List.of());
        var loss = new Dashboard(first, new BigDecimal("3"), new BigDecimal("5"), List.of(), List.of());
        assertEquals(new BigDecimal("0.12"), low.savingsRate().orElseThrow());
        assertEquals(new BigDecimal("-66.67"), loss.savingsRate().orElseThrow());
    }
}
