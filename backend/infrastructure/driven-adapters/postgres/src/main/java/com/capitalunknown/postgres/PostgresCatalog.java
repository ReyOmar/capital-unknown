package com.capitalunknown.postgres;

import com.capitalunknown.model.catalog.CatalogFailure;
import com.capitalunknown.model.catalog.CatalogFailure.Reason;
import com.capitalunknown.model.catalog.Classification;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.function.Supplier;

@Repository
public class PostgresCatalog implements CatalogGateway {
    private final DatabaseClient db;
    private final TransactionalOperator transactions;

    public PostgresCatalog(DatabaseClient db, ReactiveTransactionManager manager) {
        this.db = db;
        this.transactions = TransactionalOperator.create(manager);
    }

    @Override
    public <T> Mono<T> locked(UUID owner, Supplier<Mono<T>> action) {
        return transactions.execute(status -> db.sql("SELECT id FROM finance.owner WHERE id=:owner FOR UPDATE")
                .bind("owner", owner).map(row -> row.get("id", UUID.class)).one()
                .switchIfEmpty(Mono.error(new CatalogFailure(Reason.RESOURCE_NOT_FOUND)))
                .then(Mono.defer(action))).single();
    }

    @Override
    public Flux<Item> list(UUID owner, boolean tags, boolean archived) {
        return db.sql("""
                SELECT * FROM finance.catalog_current WHERE owner_id=:owner
                AND (kind='TAG')=:tags AND archived=:archived ORDER BY kind, name, id
                """).bind("owner", owner).bind("tags", tags).bind("archived", archived).map(this::item).all();
    }

    @Override
    public Mono<Item> find(UUID owner, UUID id) {
        return db.sql("SELECT * FROM finance.catalog_current WHERE owner_id=:owner AND id=:id")
                .bind("owner", owner).bind("id", id).map(this::item).one();
    }

    @Override
    public Mono<Item> receipt(UUID owner, String operation, UUID key) {
        return db.sql("""
                SELECT * FROM finance.catalog_revision WHERE owner_id=:owner AND operation=:op AND request_key=:key
                """).bind("owner", owner).bind("op", operation).bind("key", key).map(this::item).one();
    }

    @Override
    public Mono<Item> append(UUID owner, String operation, UUID key, Item item) {
        return db.sql("""
                INSERT INTO finance.catalog_revision(owner_id,id,kind,name,color,icon,archived,version,operation,request_key)
                VALUES (:owner,:id,:kind,:name,:color,:icon,:archived,:version,:op,:key) RETURNING *
                """).bind("owner", owner).bind("id", item.id()).bind("kind", item.kind().name())
                .bind("name", item.style().name()).bind("color", item.style().color()).bind("icon", item.style().icon())
                .bind("archived", item.archived()).bind("version", item.version()).bind("op", operation)
                .bind("key", key).map(this::item).one();
    }

    @Override
    public Mono<Classification> assign(UUID owner, Classification selection) {
        var category = db.sql("""
                INSERT INTO finance.movement_classification(owner_id,movement_id,revision,kind,category_id,category_version)
                SELECT c.owner_id,:movement,:revision,c.kind,c.id,
                       CASE WHEN c.archived THEN p.category_version ELSE c.version END
                FROM finance.catalog_current c
                LEFT JOIN finance.movement_classification p ON p.owner_id=c.owner_id AND p.category_id=c.id
                    AND p.movement_id=:movement AND p.revision=(:revision - 1)
                WHERE c.owner_id=:owner AND c.id=:category AND c.kind=:kind
                    AND (NOT c.archived OR p.category_id IS NOT NULL)
                """).bind("owner", owner).bind("movement", selection.movement()).bind("revision", selection.revision())
                .bind("category", selection.category()).bind("kind", selection.kind().name()).fetch().rowsUpdated();
        return category.flatMap(this::requireActive)
                .thenMany(Flux.fromIterable(selection.tags()).concatMap(tag -> db.sql("""
                        INSERT INTO finance.movement_tag(owner_id,movement_id,revision,tag_id,tag_version)
                        SELECT c.owner_id,:movement,:revision,c.id,
                               CASE WHEN c.archived THEN p.tag_version ELSE c.version END
                        FROM finance.catalog_current c
                        LEFT JOIN finance.movement_tag p ON p.owner_id=c.owner_id AND p.tag_id=c.id
                            AND p.movement_id=:movement AND p.revision=(:revision - 1)
                        WHERE c.owner_id=:owner AND c.id=:tag AND c.kind='TAG'
                            AND (NOT c.archived OR p.tag_id IS NOT NULL)
                        """).bind("owner", owner).bind("movement", selection.movement())
                        .bind("revision", selection.revision()).bind("tag", tag).fetch().rowsUpdated()
                        .flatMap(this::requireActive))).then(Mono.just(selection));
    }

    private Mono<Void> requireActive(long count) {
        return count == 1 ? Mono.empty() : Mono.error(new CatalogFailure(Reason.RESOURCE_NOT_FOUND));
    }

    @Override
    public Flux<Item> history(UUID owner, UUID movement, long revision) {
        return db.sql("""
                SELECT c.* FROM finance.catalog_revision c JOIN (
                    SELECT owner_id,category_id AS id,category_version AS version FROM finance.movement_classification
                    WHERE owner_id=:owner AND movement_id=:movement AND revision=:revision
                    UNION ALL
                    SELECT owner_id,tag_id,tag_version FROM finance.movement_tag
                    WHERE owner_id=:owner AND movement_id=:movement AND revision=:revision
                ) r USING (owner_id,id,version) ORDER BY kind,name,id
                """).bind("owner", owner).bind("movement", movement).bind("revision", revision).map(this::item).all();
    }

    private Item item(Readable row) {
        var style = new Item.Style(row.get("name", String.class), row.get("color", String.class),
                row.get("icon", String.class));
        return new Item(row.get("id", UUID.class), Item.Kind.valueOf(row.get("kind", String.class)),
                style, row.get("archived", Boolean.class), row.get("version", Long.class));
    }
}
