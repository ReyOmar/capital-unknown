package com.capitalunknown.model.recurring.gateways;

import com.capitalunknown.model.recurring.Series;
import com.capitalunknown.model.recurring.Series.Change;
import com.capitalunknown.model.recurring.Series.Receipt;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface SeriesGateway {
    Flux<Series> list(UUID owner);
    Mono<Series> find(UUID owner, UUID id);
    Mono<Series> created(UUID owner, UUID key);
    Mono<UUID> create(UUID owner, UUID key, Series.Plan plan, long categoryVersion);
    Mono<Change> change(UUID owner, UUID key);
    Mono<Change> saveChange(UUID owner, UUID key, Change change);
    Mono<Receipt> receipt(UUID owner, UUID key);
    Mono<Receipt> saveReceipt(UUID owner, UUID key, Receipt receipt);
}
