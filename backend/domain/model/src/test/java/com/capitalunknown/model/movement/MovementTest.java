package com.capitalunknown.model.movement;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.catalog.Item;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MovementTest {
    private final Instant now = Instant.parse("2025-02-01T04:59:59Z");
    private final LocalDate today = LocalDate.of(2025, 1, 31);
    private final Account cash = Account.open(UUID.randomUUID(), "Caja", Account.Kind.CASH, "COP", "100");

    private Movement.Details details(String amount) {
        return new Movement.Details(new BigDecimal(amount), today, "Test", null, UUID.randomUUID(), List.of());
    }

    @Test
    void transfersRequireTwoAccountsAndCannotBeReclassified() {
        var card = Account.open(UUID.randomUUID(), "Tarjeta", Account.Kind.CREDIT_CARD, "COP", "40");
        var payment = new Movement.Details(new BigDecimal("40"), today, "Pago", null, null, List.of(), card.id());
        var transfer = Movement.transfer(cash.id(), payment, now);
        transfer.validate(cash, null, today);
        transfer.validateDestination(card, null);
        assertEquals(new BigDecimal("-40.00"), transfer.effect());
        assertThrows(MovementFailure.class, () -> Movement.transfer(card.id(), payment, now));
        assertThrows(MovementFailure.class, () -> Movement.transfer(cash.id(), details("1"), now));
        assertThrows(MovementFailure.class, () -> Movement.record(cash.id(), Item.Kind.EXPENSE, payment, now));
        assertThrows(MovementFailure.class, () -> transfer.revise(1, details("1"), now));
        var archived = card.edit(new Account.Edit("Tarjeta", true, 1));
        assertThrows(MovementFailure.class, () -> transfer.validateDestination(archived, null));
        var cancelled = transfer.revise(1, null, now);
        cancelled.validateDestination(archived, transfer);
        assertEquals(BigDecimal.ZERO, cancelled.effect());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "100000000000000000"})
    void requiresPositiveExactMoney(String value) {
        assertThrows(MovementFailure.class, () -> details(value));
    }

    @Test
    void normalizesTagsAndRejectsDuplicates() {
        var tag = UUID.randomUUID();
        assertThrows(MovementFailure.class, () -> new Movement.Details(BigDecimal.ONE, today, "Test",
                null, UUID.randomUUID(), List.of(tag, tag)));
        assertThrows(MovementFailure.class, () -> new Movement.Details(BigDecimal.ONE, today, "  ",
                null, UUID.randomUUID(), List.of()));
        assertEquals(new BigDecimal("1.00"), details("1").amount());
    }

    @Test
    void keepsPreviousRevisionsAndRemovesOnlyCurrentEffect() {
        var expense = Movement.record(cash.id(), Item.Kind.EXPENSE, details("20"), now);
        var corrected = expense.revise(1, details("15"), now.plusSeconds(1));
        var cancelled = corrected.revise(2, null, now.plusSeconds(2));
        assertEquals(new BigDecimal("-20.00"), expense.effect());
        assertEquals(new BigDecimal("-15.00"), corrected.effect());
        assertEquals(BigDecimal.ZERO, cancelled.effect());
        assertEquals(expense.createdAt(), cancelled.createdAt());
        assertThrows(MovementFailure.class, () -> corrected.revise(1, null, now));
        assertThrows(MovementFailure.class, () -> cancelled.revise(3, details("1"), now));
    }

    @Test
    void enforcesLocalDayAndResultingBalanceRange() {
        var max = Movement.record(cash.id(), Item.Kind.INCOME, details("99999999999999999.99"), now);
        assertThrows(MovementFailure.class, () -> max.validate(cash, null, today));
        var small = Movement.record(cash.id(), Item.Kind.INCOME, details("0.01"), now);
        assertThrows(MovementFailure.class, () -> small.validate(cash, null, today.minusDays(1)));
        small.validate(cash, null, today);
        var archived = cash.edit(new Account.Edit("Caja", true, 1));
        assertThrows(MovementFailure.class, () -> small.validate(archived, null, today));
        small.revise(1, null, now).validate(archived, small, today);
    }
}
