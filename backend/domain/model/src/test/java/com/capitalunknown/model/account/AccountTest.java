package com.capitalunknown.model.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountTest {
    private final UUID owner = UUID.randomUUID();

    @Test
    void signsDebtOnceAndKeepsExactScale() {
        for (var kind : Account.Kind.values()) {
            var account = Account.open(owner, " Test ", kind, "COP", "99999999999999999.99");
            String sign = kind == Account.Kind.CREDIT_CARD ? "-" : "";
            assertEquals(sign + "99999999999999999.99", account.signedOpening().toPlainString());
            assertEquals("Test", account.name());
            assertEquals(new BigDecimal("0.00"), Account.open(owner, "Zero", kind, "COP", "0").signedOpening());
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "-1", "01", "1.234", "1E3", "1,2", " 1", "100000000000000000"})
    void rejectsInvalidMoney(String value) {
        assertThrows(AccountFailure.class, () -> Account.open(owner, "A", Account.Kind.CASH, "COP", value));
    }

    @Test
    void validatesMetadataAndPreservesOpeningOnArchive() {
        var cash = Account.Kind.CASH;
        assertThrows(AccountFailure.class, () -> Account.open(owner, " ", cash, "COP", "0"));
        assertThrows(AccountFailure.class, () -> Account.open(owner, "A".repeat(151), cash, "COP", "0"));
        assertThrows(AccountFailure.class, () -> Account.open(owner, "A", null, "COP", "0"));
        assertThrows(AccountFailure.class, () -> Account.open(owner, "A", cash, "USD", "0"));
        assertThrows(AccountFailure.class, () -> new Account.Edit("A", true, 0));
        var active = Account.open(owner, "A", cash, "COP", "1.5");
        var renamed = active.edit(new Account.Edit("B", false, 1));
        assertEquals("B", renamed.name());
        assertThrows(AccountFailure.class, () -> renamed.edit(new Account.Edit("C", true, 1)));
        var archived = renamed.edit(new Account.Edit("B", true, 2));
        assertTrue(archived.archived());
        assertEquals(active.signedOpening(), archived.signedOpening());
        assertEquals(active.createdAt(), archived.createdAt());
        assertThrows(AccountFailure.class, () -> archived.edit(new Account.Edit("C", false, 3)));
    }
}
