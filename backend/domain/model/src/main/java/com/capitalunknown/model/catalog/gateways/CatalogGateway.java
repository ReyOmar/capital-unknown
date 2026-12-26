package com.capitalunknown.model.catalog.gateways;

import com.capitalunknown.model.catalog.Classification;
import com.capitalunknown.model.catalog.Item;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.function.Supplier;

public interface CatalogGateway {
    Flux<Item> list(UUID owner, boolean tags, boolean archived);
    Mono<Item> find(UUID owner, UUID id);
    Mono<Item> receipt(UUID owner, String operation, UUID key);
    Mono<Item> append(UUID owner, String operation, UUID key, Item item);
    <T> Mono<T> locked(UUID owner, Supplier<Mono<T>> action);
    Mono<Classification> assign(UUID owner, Classification classification);
    Flux<Item> history(UUID owner, UUID movement, long revision);
}
