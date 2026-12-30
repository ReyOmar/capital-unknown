package com.capitalunknown.usecase.movement;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.movement.MovementFailure.Reason;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import com.capitalunknown.model.recurring.Series;
import com.capitalunknown.model.recurring.Series.Change;
import com.capitalunknown.model.recurring.Series.Receipt;
import com.capitalunknown.model.recurring.gateways.SeriesGateway;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.UUID;

public record RecurringService(SeriesGateway series, AccountGateway accounts, CatalogGateway catalog,
                               MovementUseCases movements, OwnerDirectory owners, Clock clock) {
    public record Reminder(Series series, boolean due) {}

    public Flux<Reminder> list(UUID owner) {
        return owners.profile(owner).flatMapMany(profile -> {
            var today = LocalDate.now(clock.withZone(ZoneId.of(profile.timeZone())));
            return series.list(owner).sort(Comparator.comparing(Series::paused).thenComparing(Series::nextDate))
                    .map(s -> new Reminder(s, !s.paused() && !s.nextDate().isAfter(today)));
        });
    }

    private Mono<Series> find(UUID owner, UUID id) {
        return series.find(owner, id).switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)));
    }

    public Mono<UUID> create(UUID owner, UUID key, Series.Plan plan) {
        return catalog.locked(owner, () -> series.created(owner, key).map(saved -> {
            if (!saved.plan().equals(plan)) {
                throw new MovementFailure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved.id();
        }).switchIfEmpty(Mono.defer(() -> validate(owner, plan)
                .flatMap(item -> series.create(owner, key, plan, item.version())))));
    }

    private Mono<Item> validate(UUID owner, Series.Plan plan) {
        return accounts.find(owner, plan.accountId())
                .switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)))
                .flatMap(account -> {
                    if (account.archived() || (plan.kind() == Item.Kind.INCOME && account.kind() == Account.Kind.CREDIT_CARD)) {
                        return Mono.error(new MovementFailure(Reason.INVALID_ACCOUNT));
                    }
                    return catalog.find(owner, plan.template().categoryId())
                            .switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)))
                            .filter(item -> !item.archived() && item.kind() == plan.kind())
                            .switchIfEmpty(Mono.error(new MovementFailure(Reason.INVALID_DETAILS)));
                });
    }

    public Mono<Void> setPaused(UUID owner, UUID key, UUID id, long version, boolean paused) {
        var change = new Change(id, version + 1, paused);
        return catalog.locked(owner, () -> series.change(owner, key).map(saved -> {
            if (!saved.equals(change)) {
                throw new MovementFailure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved;
        }).switchIfEmpty(Mono.defer(() -> find(owner, id).flatMap(current -> {
            if (current.version() != version) {
                return Mono.error(new MovementFailure(Reason.STALE_VERSION));
            }
            return series.saveChange(owner, key, change);
        })))).then();
    }

    public Mono<UUID> confirm(UUID owner, UUID key, UUID id, LocalDate date) {
        return catalog.locked(owner, () -> series.receipt(owner, key).map(saved -> {
            if (!saved.seriesId().equals(id) || !saved.dueDate().equals(date)) {
                throw new MovementFailure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved;
        }).switchIfEmpty(Mono.defer(() -> find(owner, id).flatMap(current ->
                movements.confirm(owner, key, current.plan().accountId(), current.plan().kind(), current.occurrence(date))
                        .flatMap(movement -> series.saveReceipt(owner, key, new Receipt(id, date, movement.id()))))))
                .map(Receipt::movementId));
    }
}
