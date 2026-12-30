package com.capitalunknown.model.movement.gateways;

import com.capitalunknown.model.movement.Movement;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface ExchangeGateway {
    record Receipt(String fingerprint, int imported) {}
    record ExportRow(LocalDate date, Movement.Kind kind, String account, String category, String destination,
                     BigDecimal amount, String description, String notes) {}

    Mono<Boolean> duplicate(UUID owner, Movement entry);
    Flux<ExportRow> export(UUID owner);
    Mono<Receipt> receipt(UUID owner, UUID key);
    Mono<Receipt> save(UUID owner, UUID key, Receipt receipt);
}
