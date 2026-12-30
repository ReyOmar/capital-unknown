package com.capitalunknown.postgres;

import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.movement.MovementFailure.Reason;
import com.capitalunknown.model.movement.Search;
import com.capitalunknown.model.movement.gateways.MovementGateway;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Repository
public class PostgresMovements implements MovementGateway {
    private final DatabaseClient db;

    public PostgresMovements(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Movement> current(UUID owner, UUID id) {
        return db.sql("""
                SELECT * FROM finance.movement_detail WHERE owner_id=:owner AND id=:id AND version=current_version
                """).bind("owner", owner).bind("id", id).map(this::read).one();
    }

    @Override
    public Flux<Movement> history(UUID owner, UUID id) {
        return db.sql("SELECT * FROM finance.movement_detail WHERE owner_id=:owner AND id=:id ORDER BY version")
                .bind("owner", owner).bind("id", id).map(this::read).all();
    }

    @Override
    public Mono<Movement> receipt(Intent intent) {
        return db.sql("""
                SELECT * FROM finance.movement_detail WHERE owner_id=:owner AND operation=:operation AND request_key=:key
                """).bind("owner", intent.owner()).bind("operation", intent.operation()).bind("key", intent.key())
                .map(this::read).one();
    }

    @Override
    public Mono<Movement> append(Intent intent, Movement movement) {
        var fields = movement.details();
        var insert = db.sql("""
                INSERT INTO finance.movement_revision
                    (owner_id,movement_id,version,amount,effective_date,description,notes,status,updated_at,operation,request_key,kind)
                VALUES (:owner,:id,:version,:amount,:date,:description,:notes,:status,:time,:operation,:key,:kind)
                """).bind("owner", intent.owner()).bind("id", movement.id()).bind("version", movement.version())
                .bind("amount", fields.amount()).bind("date", fields.effectiveDate()).bind("description", fields.description())
                .bind("status", movement.status().name()).bind("time", movement.updatedAt())
                .bind("operation", intent.operation()).bind("key", intent.key()).bind("kind", movement.kind().name());
        insert = fields.notes() == null ? insert.bindNull("notes", String.class) : insert.bind("notes", fields.notes());
        return advance(intent, movement).then(insert.fetch().rowsUpdated()).thenReturn(movement);
    }

    private Mono<Void> advance(Intent intent, Movement movement) {
        UUID owner = intent.owner();
        if (movement.version() == 1) {
            var insert = db.sql("""
                    INSERT INTO finance.movement(owner_id,id,account_id,kind,created_at,destination_id,origin)
                    VALUES (:owner,:id,:account,:kind,:created,:destination,:origin)
                    """).bind("owner", owner).bind("id", movement.id()).bind("account", movement.accountId())
                    .bind("kind", movement.kind().name()).bind("created", movement.createdAt())
                    .bind("origin", switch (intent.operation()) {
                        case CONFIRM -> "RECURRING";
                        case IMPORT -> "CSV";
                        default -> "MANUAL";
                    });
            return optional(insert, "destination", movement.details().destinationId(), UUID.class).then();
        }
        return db.sql("""
                UPDATE finance.movement SET current_version=current_version+1
                WHERE owner_id=:owner AND id=:id AND current_version=:previous
                """).bind("owner", owner).bind("id", movement.id()).bind("previous", movement.version() - 1)
                .fetch().rowsUpdated().flatMap(n -> n == 1 ? Mono.empty() : Mono.error(new MovementFailure(Reason.STALE_VERSION)));
    }

    private record Result(long total, Movement movement) {}

    @Override
    public Mono<Search.Page> search(UUID owner, Search filter) {
        // The count and the page share one snapshot, including when the offset exceeds the total.
        String order = filter.ascending() ? "effective_date ASC, id ASC" : "effective_date DESC, id DESC";
        String sql = """
                WITH matches AS (
                    SELECT * FROM finance.movement_detail
                    WHERE owner_id=:owner AND version=current_version
                      AND (CAST(:account AS uuid) IS NULL OR account_id=:account OR destination_id=:account)
                      AND (CAST(:category AS uuid) IS NULL OR category_id=:category)
                      AND (cardinality(CAST(:tags AS uuid[]))=0 OR tag_ids && :tags)
                      AND (CAST(:q AS text) IS NULL OR strpos(lower(description),lower(:q))>0)
                      AND (CAST(:start AS date) IS NULL OR effective_date>=:start)
                      AND (CAST(:endDate AS date) IS NULL OR effective_date<=:endDate)
                      AND (CAST(:min AS numeric) IS NULL OR amount>=:min)
                      AND (CAST(:max AS numeric) IS NULL OR amount<=:max)
                      AND (CAST(:status AS text) IS NULL OR status=:status)
                )
                SELECT p.*, totals.total FROM (SELECT count(*) AS total FROM matches) totals
                LEFT JOIN (SELECT * FROM matches ORDER BY %s LIMIT :size OFFSET :offset) p ON TRUE
                WHERE (CAST(:account AS uuid) IS NULL OR EXISTS
                    (SELECT 1 FROM finance.account WHERE owner_id=:owner AND id=:account))
                  AND (CAST(:category AS uuid) IS NULL OR EXISTS
                    (SELECT 1 FROM finance.catalog_current WHERE owner_id=:owner AND id=:category AND kind<>'TAG'))
                  AND NOT EXISTS (SELECT 1 FROM unnest(CAST(:tags AS uuid[])) AS requested(tag)
                    WHERE NOT EXISTS (SELECT 1 FROM finance.catalog_current
                        WHERE owner_id=:owner AND id=requested.tag AND kind='TAG'))
                ORDER BY %s
                """.formatted(order, order);
        var query = db.sql(sql).bind("owner", owner).bind("size", filter.size())
                .bind("offset", (long) filter.page() * filter.size()).bind("tags", filter.tags().toArray(UUID[]::new));
        query = optional(query, "account", filter.account(), UUID.class);
        query = optional(query, "category", filter.category(), UUID.class);
        query = optional(query, "q", filter.query(), String.class);
        query = optional(query, "start", filter.from(), LocalDate.class);
        query = optional(query, "endDate", filter.to(), LocalDate.class);
        query = optional(query, "min", filter.min(), BigDecimal.class);
        query = optional(query, "max", filter.max(), BigDecimal.class);
        query = optional(query, "status", filter.status() == null ? null : filter.status().name(), String.class);
        return query.map(row -> new Result(row.get("total", Long.class), row.get("id") == null ? null : read(row)))
                .all().switchIfEmpty(Mono.error(new MovementFailure(Reason.RESOURCE_NOT_FOUND)))
                .collectList().map(rows -> new Search.Page(rows.getFirst().movement() == null ? List.of()
                        : rows.stream().map(Result::movement).toList(), rows.getFirst().total()));
    }

    private DatabaseClient.GenericExecuteSpec optional(DatabaseClient.GenericExecuteSpec query, String key,
                                                       Object value, Class<?> type) {
        return value == null ? query.bindNull(key, type) : query.bind(key, value);
    }

    private Movement read(Readable row) {
        var details = new Movement.Details(row.get("amount", BigDecimal.class), row.get("effective_date", LocalDate.class),
                row.get("description", String.class), row.get("notes", String.class), row.get("category_id", UUID.class),
                Arrays.asList(row.get("tag_ids", UUID[].class)), row.get("destination_id", UUID.class));
        return new Movement(row.get("id", UUID.class), row.get("account_id", UUID.class),
                Movement.Kind.valueOf(row.get("kind", String.class)), details, row.get("version", Long.class),
                Movement.Status.valueOf(row.get("status", String.class)), row.get("created_at", Instant.class),
                row.get("updated_at", Instant.class));
    }
}
