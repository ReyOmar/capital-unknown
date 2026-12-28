package com.capitalunknown.postgres;

import com.capitalunknown.model.budget.Budget;
import com.capitalunknown.model.budget.gateways.BudgetGateway;
import com.capitalunknown.model.catalog.Item;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Repository
public class PostgresBudgets implements BudgetGateway {
    private final DatabaseClient db;

    public PostgresBudgets(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<Budget> list(UUID owner, YearMonth month) {
        return db.sql("""
                SELECT DISTINCT ON (target_id) * FROM finance.budget_revision
                WHERE owner_id=:owner AND month_start=:month ORDER BY target_id,version DESC
                """).bind("owner", owner).bind("month", month.atDay(1)).map(this::read).all();
    }

    @Override
    public Mono<Budget> receipt(UUID owner, UUID key) {
        return db.sql("SELECT * FROM finance.budget_revision WHERE owner_id=:owner AND request_key=:key")
                .bind("owner", owner).bind("key", key).map(this::read).one();
    }

    @Override
    public Mono<Long> version(UUID owner, YearMonth month, UUID target) {
        return db.sql("""
                SELECT COALESCE(max(version),0) AS current_version FROM finance.budget_revision
                WHERE owner_id=:owner AND month_start=:month AND target_id=:target
                """).bind("owner", owner).bind("month", month.atDay(1)).bind("target", target)
                .map(row -> row.get("current_version", Long.class)).one();
    }

    @Override
    public Mono<Budget> append(UUID owner, UUID key, Budget budget, long targetVersion) {
        return db.sql("""
                INSERT INTO finance.budget_revision
                    (owner_id,month_start,target_id,target_version,kind,limit_amount,version,request_key)
                VALUES (:owner,:month,:target,:revision,:kind,:amount,:version,:key) RETURNING *
                """).bind("owner", owner).bind("month", budget.month().atDay(1))
                .bind("target", budget.targetId()).bind("revision", targetVersion).bind("kind", budget.kind().name())
                .bind("amount", budget.limit()).bind("version", budget.version()).bind("key", key)
                .map(this::read).one();
    }

    private Budget read(Readable row) {
        return new Budget(YearMonth.from(row.get("month_start", LocalDate.class)), row.get("target_id", UUID.class),
                Item.Kind.valueOf(row.get("kind", String.class)), row.get("limit_amount", BigDecimal.class),
                row.get("version", Long.class));
    }
}
