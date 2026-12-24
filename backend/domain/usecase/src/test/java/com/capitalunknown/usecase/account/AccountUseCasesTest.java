package com.capitalunknown.usecase.account;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.AccountFailure;
import com.capitalunknown.model.account.gateways.AccountGateway;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountUseCasesTest {
    private final AccountGateway gateway = mock(AccountGateway.class);
    private final AccountUseCases cases = new AccountUseCases(gateway);
    private final UUID owner = UUID.randomUUID();
    private final UUID key = UUID.randomUUID();

    @Test
    void invalidOpeningDoesNotIssueWrite() {
        StepVerifier.create(cases.open(owner, key, "A", Account.Kind.CASH, "COP", "-1"))
                .expectError(AccountFailure.class).verify();
        verifyNoInteractions(gateway);
    }

    @Test
    void scopesEditsAndTreatsInvisibleRowsAsMissing() {
        var id = UUID.randomUUID();
        when(gateway.write(any(), any())).thenAnswer(call -> call.<Supplier<Mono<Account>>>getArgument(1).get());
        when(gateway.find(owner, id)).thenReturn(Mono.empty());
        StepVerifier.create(cases.edit(owner, id, key, "New", false, 1))
                .expectErrorMatches(e -> e instanceof AccountFailure failure
                        && failure.reason() == AccountFailure.Reason.NOT_FOUND).verify();
        when(gateway.insert(any())).thenAnswer(call -> Mono.just(call.<Account>getArgument(0)));
        StepVerifier.create(cases.open(owner, key, "A", Account.Kind.CREDIT_CARD, "COP", "5"))
                .assertNext(account -> {
                    assertEquals(owner, account.ownerId());
                    assertEquals("-5.00", account.signedOpening().toPlainString());
                }).verifyComplete();
    }
}
