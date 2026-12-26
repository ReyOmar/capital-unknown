package com.capitalunknown.usecase.catalog;

import com.capitalunknown.model.catalog.CatalogFailure;
import com.capitalunknown.model.catalog.CatalogFailure.Reason;
import com.capitalunknown.model.catalog.Classification;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public class CatalogUseCases {
    private final CatalogGateway catalog;

    public CatalogUseCases(CatalogGateway catalog) {
        this.catalog = catalog;
    }

    public Flux<Item> list(UUID owner, boolean tags, boolean archived) {
        return catalog.list(owner, tags, archived);
    }

    public record Change(UUID id, Item.Kind kind, Item.Style style, boolean archived, long expected) {
        public Change {
            if (id == null && kind == null) {
                throw new CatalogFailure(Reason.INVALID_KIND);
            }
            if (id == null ? expected != 0 || archived : expected < 1) {
                throw new CatalogFailure(Reason.INVALID_VERSION);
            }
        }

        boolean matches(Item saved) {
            return saved.style().equals(style) && saved.archived() == archived && saved.version() - 1 == expected
                    && (kind == null || saved.kind() == kind);
        }
    }

    // A null kind means a category edit. Category kinds never change.
    public Mono<Item> save(UUID owner, UUID key, Change change) {
        boolean tag = change.kind() == Item.Kind.TAG;
        String path = tag ? "/tags" : "/categories";
        String operation = change.id() == null ? "POST " + path : "PATCH " + path + "/" + change.id();
        return catalog.locked(owner, () -> catalog.receipt(owner, operation, key)
                .map(saved -> {
                    if (!change.matches(saved)) {
                        throw new CatalogFailure(Reason.IDEMPOTENCY_CONFLICT);
                    }
                    return saved;
                })
                .switchIfEmpty(Mono.defer(() -> next(owner, change, tag)
                        .flatMap(item -> catalog.append(owner, operation, key, item)))));
    }

    private Mono<Item> next(UUID owner, Change change, boolean tag) {
        if (change.id() == null) {
            return Mono.just(new Item(UUID.randomUUID(), change.kind(), change.style(), false, 1));
        }
        return catalog.find(owner, change.id()).filter(item -> (item.kind() == Item.Kind.TAG) == tag)
                .switchIfEmpty(Mono.error(new CatalogFailure(Reason.RESOURCE_NOT_FOUND)))
                .map(item -> item.revise(change.style(), change.archived(), change.expected()));
    }

    public Mono<Classification> classify(UUID owner, Classification classification) {
        return catalog.locked(owner, () -> catalog.assign(owner, classification));
    }

    public Flux<Item> history(UUID owner, UUID movement, long revision) {
        return catalog.history(owner, movement, revision);
    }
}
