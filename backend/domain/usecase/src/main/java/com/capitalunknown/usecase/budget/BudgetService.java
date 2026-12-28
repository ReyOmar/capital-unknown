package com.capitalunknown.usecase.budget;

import com.capitalunknown.model.budget.Budget;
import com.capitalunknown.model.budget.gateways.BudgetGateway;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.YearMonth;
import java.util.UUID;

public record BudgetService(BudgetGateway budgets, CatalogGateway catalog) {
    public Flux<Budget.Progress> list(UUID owner, YearMonth month) {
        return budgets.list(owner, month);
    }

    public Mono<Budget> save(UUID owner, UUID key, Budget.Change change) {
        return catalog.locked(owner, () -> budgets.receipt(owner, key).map(change::replay)
                .switchIfEmpty(Mono.defer(() -> catalog.find(owner, change.targetId())
                        .switchIfEmpty(Mono.error(new Budget.Failure(Budget.Reason.RESOURCE_NOT_FOUND)))
                        .flatMap(target -> budgets.version(owner, change.month(), target.id())
                                .map(version -> change.apply(target, version))
                                .flatMap(next -> budgets.append(owner, key, next, target.version()))))));
    }
}
