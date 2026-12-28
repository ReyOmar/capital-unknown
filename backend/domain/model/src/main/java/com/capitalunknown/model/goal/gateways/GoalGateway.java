package com.capitalunknown.model.goal.gateways;

import com.capitalunknown.model.goal.Goal;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

public interface GoalGateway {
    Flux<Goal> list(UUID owner);
    Mono<Goal> find(UUID owner, UUID id);
    Mono<Goal> receipt(UUID owner, UUID key);
    Mono<UUID> create(UUID owner, UUID key, Goal.Plan plan);
    Mono<BigDecimal> entry(UUID owner, UUID id, UUID key);
    Mono<Void> append(UUID owner, UUID id, UUID key, BigDecimal delta);
}
