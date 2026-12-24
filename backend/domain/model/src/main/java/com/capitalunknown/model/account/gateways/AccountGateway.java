package com.capitalunknown.model.account.gateways;

import com.capitalunknown.model.account.Account;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.function.Supplier;

public interface AccountGateway {
    Flux<Account> list(UUID owner, boolean archived);
    Mono<Account> find(UUID owner, UUID id);
    Mono<Account> insert(Account account);
    Mono<Account> update(Account account);

    // Lock the owner, replay a matching success or commit the change and its receipt together.
    Mono<Account> write(Intent intent, Supplier<Mono<Account>> change);

    record Intent(UUID owner, String operation, UUID key, String payload) {}
}
