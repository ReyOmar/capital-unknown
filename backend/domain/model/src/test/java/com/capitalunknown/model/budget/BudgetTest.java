package com.capitalunknown.model.budget;

import com.capitalunknown.model.catalog.Item;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BudgetTest {
    private final YearMonth month = YearMonth.of(2026, 1);
    private final UUID id = UUID.randomUUID();

    @Test
    void rejectsInvalidLimits() {
        for (String value : new String[]{"0", "-1", "0.001", "100000000000000000"}) {
            assertThrows(Budget.Failure.class, () -> new Budget.Change(month, id, new BigDecimal(value), 0));
        }
    }

    @Test
    void checksVersionAndIntent() {
        var tag = new Item(id, Item.Kind.TAG, new Item.Style("Viaje", "#123456", "V"), false, 1);
        var command = new Budget.Change(month, id, BigDecimal.TEN, 0);
        var saved = command.apply(tag, 0);
        assertEquals(new BigDecimal("10.00"), saved.limit());
        assertEquals(saved, command.replay(saved));
        assertThrows(Budget.Failure.class, () -> command.apply(tag, 1));
        var next = new Budget.Change(month.plusMonths(1), id, BigDecimal.TEN, 0);
        assertThrows(Budget.Failure.class, () -> next.replay(saved));
    }
}
