package com.capitalunknown.model.movement.gateways;

import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.Search;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface MovementGateway {
    String IMPORT = "POST /exchange/import";
    String CONFIRM = "POST /recurring/occurrences";

    record Intent(UUID owner, String operation, UUID key) {}

    Mono<Movement> current(UUID owner, UUID id);
    Flux<Movement> history(UUID owner, UUID id);
    Mono<Movement> receipt(Intent intent);
    Mono<Movement> append(Intent intent, Movement movement);
    Mono<Search.Page> search(UUID owner, Search filter);
}
