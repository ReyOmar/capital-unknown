package com.capitalunknown.usecase.movement;

import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.model.catalog.Classification;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.movement.MovementFailure.Reason;
import com.capitalunknown.model.movement.Search;
import com.capitalunknown.model.movement.gateways.MovementGateway;
import com.capitalunknown.model.movement.gateways.MovementGateway.Intent;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

public class MovementUseCases {
    private final MovementGateway movements;
    private final AccountGateway accounts;
    private final CatalogGateway catalog;
    private final OwnerDirectory owners;
    private final Clock clock;

    public MovementUseCases(MovementGateway movements, AccountGateway accounts, CatalogGateway catalog,
                            OwnerDirectory owners, Clock clock) {
        this.movements = movements;
        this.accounts = accounts;
        this.catalog = catalog;
        this.owners = owners;
        this.clock = clock;
    }

    public Mono<Movement> get(UUID owner, UUID id) {
        return movements.current(owner, id).switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)));
    }

    public Flux<Movement> history(UUID owner, UUID id) {
        return movements.history(owner, id).switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)));
    }

    public Mono<Search.Page> search(UUID owner, Search filter) {
        return movements.search(owner, filter);
    }

    public Mono<Movement> record(UUID owner, UUID key, UUID account, Item.Kind kind, Movement.Details details) {
        return write(new Intent(owner, "POST /transactions", key),
                saved -> saved.accountId().equals(account) && saved.kind().name().equals(kind.name()) && saved.details().equals(details),
                intent -> persist(intent, Movement.record(account, kind, details, clock.instant()), null));
    }

    // The caller owns the transaction, the owner lock and the occurrence receipt.
    Mono<Movement> confirm(UUID owner, UUID key, UUID account, Item.Kind kind, Movement.Details details) {
        return persist(new Intent(owner, MovementGateway.CONFIRM, key),
                Movement.record(account, kind, details, clock.instant()), null);
    }

    // The exchange service holds the owner lock and stores a single receipt for the entire selection.
    Mono<Movement> importEntry(UUID owner, Movement entry) {
        return persist(new Intent(owner, MovementGateway.IMPORT, UUID.randomUUID()), entry, null);
    }

    public Mono<Movement> transfer(UUID owner, UUID key, UUID source, Movement.Details details) {
        return write(new Intent(owner, "POST /transfers", key),
                saved -> saved.accountId().equals(source) && saved.details().equals(details),
                intent -> persist(intent, Movement.transfer(source, details, clock.instant()), null));
    }

    public Mono<Movement> revise(UUID owner, UUID key, UUID id, long expected, Movement.Details replacement) {
        String operation = replacement == null ? "POST /transactions/" + id + "/void" : "PATCH /transactions/" + id;
        return write(new Intent(owner, operation, key),
                saved -> saved.version() - 1 == expected && (replacement == null || saved.details().equals(replacement)),
                intent -> get(owner, id).flatMap(old ->
                        persist(intent, old.revise(expected, replacement, clock.instant()), old)));
    }

    private Mono<Movement> write(Intent intent, Predicate<Movement> matches, Function<Intent, Mono<Movement>> create) {
        return catalog.locked(intent.owner(), () -> movements.receipt(intent).map(saved -> {
            if (!matches.test(saved)) {
                throw new MovementFailure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved;
        }).switchIfEmpty(Mono.defer(() -> create.apply(intent))));
    }

    private Mono<Movement> persist(Intent intent, Movement next, Movement old) {
        UUID owner = intent.owner();
        return accounts.find(owner, next.accountId())
                .switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)))
                .flatMap(account -> owners.profile(owner).flatMap(profile -> {
                    next.validate(account, old, next.updatedAt().atZone(ZoneId.of(profile.timeZone())).toLocalDate());
                    if (next.kind() == Movement.Kind.TRANSFER) {
                        return accounts.find(owner, next.details().destinationId())
                                .switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)))
                                .flatMap(target -> {
                                    next.validateDestination(target, old);
                                    return movements.append(intent, next);
                                });
                    }
                    var classification = new Classification(next.id(), next.version(), Item.Kind.valueOf(next.kind().name()),
                            next.details().categoryId(), next.details().tagIds());
                    return movements.append(intent, next)
                            .flatMap(saved -> catalog.assign(owner, classification).thenReturn(saved));
                }));
    }
}
