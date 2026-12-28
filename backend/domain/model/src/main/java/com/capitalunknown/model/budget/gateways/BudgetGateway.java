package com.capitalunknown.model.budget.gateways;

import com.capitalunknown.model.budget.Budget;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.YearMonth;
import java.util.UUID;

public interface BudgetGateway {
    Flux<Budget.Progress> list(UUID owner, YearMonth month);
    Mono<Budget> receipt(UUID owner, UUID key);
    Mono<Long> version(UUID owner, YearMonth month, UUID target);
    Mono<Budget> append(UUID owner, UUID key, Budget budget, long targetVersion);
}
