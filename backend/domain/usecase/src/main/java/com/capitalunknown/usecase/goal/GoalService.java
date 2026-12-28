package com.capitalunknown.usecase.goal;

import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.model.dashboard.gateways.DashboardGateway;
import com.capitalunknown.model.goal.Goal;
import com.capitalunknown.model.goal.Goal.Failure;
import com.capitalunknown.model.goal.Goal.Reason;
import com.capitalunknown.model.goal.gateways.GoalGateway;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

public record GoalService(GoalGateway goals, CatalogGateway catalog, DashboardGateway dashboard,
                          OwnerDirectory owners, Clock clock) {
    public record Overview(LocalDate today, BigDecimal available, BigDecimal reserved, List<Goal> goals) {}

    private Mono<LocalDate> today(UUID owner) {
        return owners.profile(owner).map(p -> LocalDate.now(clock.withZone(ZoneId.of(p.timeZone()))));
    }

    public Mono<Overview> list(UUID owner) {
        return catalog.locked(owner, () -> today(owner).flatMap(date -> dashboard.read(owner, date.withDayOfMonth(1))
                .flatMap(summary -> goals.list(owner).collectList()
                        .map(items -> new Overview(date, summary.available(), summary.reserved(), items)))));
    }

    public Mono<UUID> create(UUID owner, UUID key, Goal.Plan plan) {
        return catalog.locked(owner, () -> goals.receipt(owner, key).map(saved -> {
            if (!saved.plan().equals(plan)) {
                throw new Failure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved.id();
        }).switchIfEmpty(Mono.defer(() -> goals.create(owner, key, plan))));
    }

    public Mono<Void> adjust(UUID owner, UUID id, UUID key, BigDecimal amount, boolean withdraw) {
        var value = Goal.positive(amount);
        var delta = withdraw ? value.negate() : value;
        return catalog.locked(owner, () -> goals.entry(owner, id, key).map(saved -> {
            if (saved.compareTo(delta) != 0) {
                throw new Failure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return true;
        }).switchIfEmpty(Mono.defer(() -> goals.find(owner, id)
                .switchIfEmpty(Mono.error(new Failure(Reason.RESOURCE_NOT_FOUND)))
                .flatMap(goal -> today(owner).flatMap(date -> dashboard.read(owner, date.withDayOfMonth(1)))
                        .flatMap(summary -> {
                            goal.validate(delta, summary.available());
                            return goals.append(owner, id, key, delta).thenReturn(true);
                        }))))).then();
    }
}
