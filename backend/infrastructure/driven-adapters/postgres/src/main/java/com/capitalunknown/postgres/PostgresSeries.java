package com.capitalunknown.postgres;

import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.recurring.Series;
import com.capitalunknown.model.recurring.Series.Change;
import com.capitalunknown.model.recurring.Series.Receipt;
import com.capitalunknown.model.recurring.gateways.SeriesGateway;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public class PostgresSeries implements SeriesGateway {
    private static final String SELECT = """
            SELECT s.*, coalesce(t.version,1) AS version, coalesce(t.paused,false) AS paused,
                (SELECT count(*) FROM finance.occurrence o
                 WHERE o.owner_id=s.owner_id AND o.series_id=s.id) AS confirmed
            FROM finance.recurring s LEFT JOIN LATERAL (
                SELECT version,paused FROM finance.recurring_status
                WHERE owner_id=s.owner_id AND series_id=s.id ORDER BY version DESC LIMIT 1
            ) t ON true WHERE s.owner_id=:owner
            """;
    private final DatabaseClient db;

    public PostgresSeries(DatabaseClient db) {
        this.db = db;
    }

    private Series read(Readable row) {
        var template = new Movement.Details(row.get("amount", BigDecimal.class), row.get("first_date", LocalDate.class),
                row.get("description", String.class), null, row.get("category_id", UUID.class), List.of());
        var plan = new Series.Plan(row.get("account_id", UUID.class), Item.Kind.valueOf(row.get("kind", String.class)),
                Series.Frequency.valueOf(row.get("frequency", String.class)), template);
        return new Series(row.get("id", UUID.class), plan, row.get("paused", Boolean.class),
                row.get("version", Long.class), row.get("confirmed", Long.class));
    }

    @Override
    public Flux<Series> list(UUID owner) {
        return db.sql(SELECT + " ORDER BY s.id").bind("owner", owner).map(this::read).all();
    }

    @Override
    public Mono<Series> find(UUID owner, UUID id) {
        return db.sql(SELECT + " AND s.id=:id").bind("owner", owner).bind("id", id).map(this::read).one();
    }

    @Override
    public Mono<Series> created(UUID owner, UUID key) {
        return db.sql(SELECT + " AND s.request_key=:key").bind("owner", owner).bind("key", key).map(this::read).one();
    }

    @Override
    public Mono<UUID> create(UUID owner, UUID key, Series.Plan plan, long categoryVersion) {
        UUID id = UUID.randomUUID();
        var template = plan.template();
        return db.sql("""
                INSERT INTO finance.recurring(owner_id,id,request_key,account_id,kind,category_id,category_version,
                    amount,description,first_date,frequency)
                VALUES (:owner,:id,:key,:account,:kind,:category,:version,:amount,:description,:first,:frequency)
                """).bind("owner", owner).bind("id", id).bind("key", key).bind("account", plan.accountId())
                .bind("kind", plan.kind().name()).bind("category", template.categoryId()).bind("version", categoryVersion)
                .bind("amount", template.amount()).bind("description", template.description())
                .bind("first", template.effectiveDate()).bind("frequency", plan.frequency().name()).then().thenReturn(id);
    }

    @Override
    public Mono<Change> change(UUID owner, UUID key) {
        return db.sql("SELECT * FROM finance.recurring_status WHERE owner_id=:owner AND request_key=:key")
                .bind("owner", owner).bind("key", key).map(row -> new Change(row.get("series_id", UUID.class),
                        row.get("version", Long.class), row.get("paused", Boolean.class))).one();
    }

    @Override
    public Mono<Change> saveChange(UUID owner, UUID key, Change change) {
        return db.sql("""
                INSERT INTO finance.recurring_status(owner_id,series_id,request_key,version,paused)
                VALUES (:owner,:id,:key,:version,:paused)
                """).bind("owner", owner).bind("id", change.seriesId()).bind("key", key)
                .bind("version", change.version()).bind("paused", change.paused()).then().thenReturn(change);
    }

    @Override
    public Mono<Receipt> receipt(UUID owner, UUID key) {
        return db.sql("SELECT * FROM finance.occurrence WHERE owner_id=:owner AND request_key=:key")
                .bind("owner", owner).bind("key", key).map(row -> new Receipt(row.get("series_id", UUID.class),
                        row.get("due_date", LocalDate.class), row.get("movement_id", UUID.class))).one();
    }

    @Override
    public Mono<Receipt> saveReceipt(UUID owner, UUID key, Receipt receipt) {
        return db.sql("""
                INSERT INTO finance.occurrence(owner_id,series_id,request_key,due_date,movement_id)
                VALUES (:owner,:id,:key,:due,:movement)
                """).bind("owner", owner).bind("id", receipt.seriesId()).bind("key", key)
                .bind("due", receipt.dueDate()).bind("movement", receipt.movementId()).then().thenReturn(receipt);
    }
}
