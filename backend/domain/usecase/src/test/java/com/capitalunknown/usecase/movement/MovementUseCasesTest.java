package com.capitalunknown.usecase.movement;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.movement.gateways.MovementGateway;
import com.capitalunknown.model.owner.Owner;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovementUseCasesTest {
    @Test
    void evaluatesFutureDatesInTheOwnersZoneBeforeWriting() {
        var owner = UUID.randomUUID();
        var cash = Account.open(owner, "Test", Account.Kind.CASH, "COP", "0");
        var clock = Clock.fixed(Instant.parse("2025-02-01T04:59:59Z"), ZoneOffset.UTC);
        var movements = mock(MovementGateway.class);
        var accounts = mock(AccountGateway.class);
        var catalog = mock(CatalogGateway.class);
        var profiles = mock(OwnerDirectory.class);
        when(catalog.locked(eq(owner), any())).thenAnswer(call -> call.<Supplier<Mono<Movement>>>getArgument(1).get());
        when(movements.receipt(any())).thenReturn(Mono.empty());
        when(accounts.find(owner, cash.id())).thenReturn(Mono.just(cash));
        when(profiles.profile(owner)).thenReturn(Mono.just(new Owner(owner, "Test", "test@example.test",
                "COP", "America/Bogota")));
        var service = new MovementUseCases(movements, accounts, catalog, profiles, clock);
        var details = new Movement.Details(BigDecimal.ONE, LocalDate.of(2025, 2, 1), "Test", null,
                UUID.randomUUID(), List.of());
        StepVerifier.create(service.record(owner, UUID.randomUUID(), cash.id(), Item.Kind.INCOME, details))
                .expectErrorMatches(e -> e instanceof MovementFailure failure
                        && failure.reason() == MovementFailure.Reason.FUTURE_DATE).verify();
        verify(movements, never()).append(any(), any());
    }
}
