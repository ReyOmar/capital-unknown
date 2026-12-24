package com.capitalunknown.usecase.account;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.AccountFailure;
import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.model.account.gateways.AccountGateway.Intent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public class AccountUseCases {
    private final AccountGateway accounts;

    public AccountUseCases(AccountGateway accounts) {
        this.accounts = accounts;
    }

    public Flux<Account> list(UUID owner, boolean archived) {
        return accounts.list(owner, archived);
    }

    public Mono<Account> get(UUID owner, UUID id) {
        return accounts.find(owner, id)
                .switchIfEmpty(Mono.error(() -> new AccountFailure(AccountFailure.Reason.NOT_FOUND)));
    }

    public Mono<Account> open(UUID owner, UUID key, String name, Account.Kind kind, String currency, String opening) {
        return Mono.defer(() -> {
            var account = Account.open(owner, name, kind, currency, opening);
            String payload = kind + "|" + currency + "|" + account.signedOpening().toPlainString() + "|" + account.name();
            return accounts.write(new Intent(owner, "POST /accounts", key, payload), () -> accounts.insert(account));
        });
    }

    public Mono<Account> edit(UUID owner, UUID id, UUID key, String name, boolean archived, long version) {
        return Mono.defer(() -> {
            var edit = new Account.Edit(name, archived, version);
            String payload = version + "|" + archived + "|" + edit.name();
            return accounts.write(new Intent(owner, "PATCH /accounts/" + id, key, payload),
                    () -> get(owner, id).map(account -> account.edit(edit)).flatMap(accounts::update));
        });
    }
}
