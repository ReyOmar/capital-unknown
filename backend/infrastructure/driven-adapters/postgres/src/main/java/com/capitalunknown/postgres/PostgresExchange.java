package com.capitalunknown.postgres;

import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.gateways.ExchangeGateway;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Repository
public class PostgresExchange implements ExchangeGateway {
    private final DatabaseClient db;

    public PostgresExchange(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Boolean> duplicate(UUID owner, Movement entry) {
        var fields = entry.details();
        return db.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM finance.movement m JOIN finance.movement_revision r
                      ON r.owner_id=m.owner_id AND r.movement_id=m.id AND r.version=m.current_version
                    WHERE m.owner_id=:owner AND m.account_id=:account AND r.status='POSTED'
                      AND r.effective_date=:date AND r.amount=:amount AND r.description=:description
                ) AS found
                """).bind("owner", owner).bind("account", entry.accountId()).bind("date", fields.effectiveDate())
                .bind("amount", fields.amount()).bind("description", fields.description())
                .map(row -> row.get("found", Boolean.class)).one();
    }

    @Override
    public Flux<ExportRow> export(UUID owner) {
        return db.sql("""
                SELECT r.effective_date,m.kind,a.name AS account,c.name AS category,d.name AS destination,
                       r.amount,r.description,r.notes
                FROM finance.movement m
                JOIN finance.movement_revision r
                  ON r.owner_id=m.owner_id AND r.movement_id=m.id AND r.version=m.current_version
                JOIN finance.account a ON a.owner_id=m.owner_id AND a.id=m.account_id
                LEFT JOIN finance.account d ON d.owner_id=m.owner_id AND d.id=m.destination_id
                LEFT JOIN finance.movement_classification k
                  ON k.owner_id=m.owner_id AND k.movement_id=m.id AND k.revision=r.version
                LEFT JOIN finance.catalog_current c ON c.owner_id=m.owner_id AND c.id=k.category_id
                WHERE m.owner_id=:owner AND r.status='POSTED'
                ORDER BY r.effective_date,m.created_at,m.id
                """).bind("owner", owner).map(row -> new ExportRow(row.get("effective_date", LocalDate.class),
                        Movement.Kind.valueOf(row.get("kind", String.class)), row.get("account", String.class),
                        row.get("category", String.class), row.get("destination", String.class),
                        row.get("amount", BigDecimal.class), row.get("description", String.class),
                        row.get("notes", String.class))).all();
    }

    @Override
    public Mono<Receipt> receipt(UUID owner, UUID key) {
        return db.sql("SELECT fingerprint,imported FROM finance.csv_receipt WHERE owner_id=:owner AND request_key=:key")
                .bind("owner", owner).bind("key", key)
                .map(row -> new Receipt(row.get("fingerprint", String.class), row.get("imported", Integer.class))).one();
    }

    @Override
    public Mono<Receipt> save(UUID owner, UUID key, Receipt receipt) {
        return db.sql("""
                INSERT INTO finance.csv_receipt(owner_id,request_key,fingerprint,imported)
                VALUES (:owner,:key,:fingerprint,:imported)
                """).bind("owner", owner).bind("key", key).bind("fingerprint", receipt.fingerprint())
                .bind("imported", receipt.imported()).then().thenReturn(receipt);
    }
}
