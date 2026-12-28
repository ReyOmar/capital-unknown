package com.capitalunknown.model.dashboard;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.movement.Movement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record Dashboard(LocalDate month, BigDecimal income, BigDecimal expenses,
                        List<Position> accounts, List<Recent> recent, BigDecimal reserved) {
    public Dashboard(LocalDate month, BigDecimal income, BigDecimal expenses,
                     List<Position> accounts, List<Recent> recent) {
        this(month, income, expenses, accounts, recent, BigDecimal.ZERO);
    }

    public record Position(UUID id, String name, Account.Kind kind, boolean archived, BigDecimal balance) {
        boolean liquid() {
            return !archived && switch (kind) {
                case CASH, SAVINGS, CHECKING, WALLET -> true;
                case CREDIT_CARD, OTHER -> false;
            };
        }
    }

    public record Recent(UUID id, Movement.Kind kind, String description, LocalDate effectiveDate,
                         String source, String destination, BigDecimal amount) {}

    public Dashboard {
        accounts = List.copyOf(accounts);
        recent = List.copyOf(recent);
    }

    public BigDecimal netWorth() {
        return accounts.stream().map(Position::balance).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal available() {
        return accounts.stream().filter(Position::liquid).map(Position::balance)
                .reduce(BigDecimal.ZERO, BigDecimal::add).subtract(reserved);
    }

    public BigDecimal balance() {
        return income.subtract(expenses);
    }

    public Optional<BigDecimal> savingsRate() {
        return income.signum() == 0 ? Optional.empty()
                : Optional.of(balance().movePointRight(2).divide(income, 2, RoundingMode.HALF_EVEN));
    }
}
