package com.capitalunknown.postgres;

import com.capitalunknown.model.goal.Goal;
import com.capitalunknown.model.goal.gateways.GoalGateway;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Repository
public class PostgresGoals implements GoalGateway {
    private final DatabaseClient db;

    public PostgresGoals(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<Goal> list(UUID owner) {
        return db.sql("SELECT * FROM finance.goal_balance WHERE owner_id=:owner ORDER BY created_at DESC,id")
                .bind("owner", owner).map(this::read).all();
    }

    @Override
    public Mono<Goal> find(UUID owner, UUID id) {
        return db.sql("SELECT * FROM finance.goal_balance WHERE owner_id=:owner AND id=:id")
                .bind("owner", owner).bind("id", id).map(this::read).one();
    }

    @Override
    public Mono<Goal> receipt(UUID owner, UUID key) {
        return db.sql("SELECT * FROM finance.goal_balance WHERE owner_id=:owner AND request_key=:key")
                .bind("owner", owner).bind("key", key).map(this::read).one();
    }

    @Override
    public Mono<UUID> create(UUID owner, UUID key, Goal.Plan plan) {
        var query = db.sql("""
                INSERT INTO finance.goal(owner_id,id,request_key,name,description,target,due_date)
                VALUES (:owner,:id,:key,:name,:description,:target,:due) RETURNING id
                """).bind("owner", owner).bind("id", UUID.randomUUID()).bind("key", key)
                .bind("name", plan.name()).bind("description", plan.description()).bind("target", plan.target());
        return (plan.dueDate() == null ? query.bindNull("due", LocalDate.class) : query.bind("due", plan.dueDate()))
                .map(row -> row.get("id", UUID.class)).one();
    }

    @Override
    public Mono<BigDecimal> entry(UUID owner, UUID id, UUID key) {
        return db.sql("SELECT delta FROM finance.goal_entry WHERE owner_id=:owner AND goal_id=:id AND request_key=:key")
                .bind("owner", owner).bind("id", id).bind("key", key).map(row -> row.get("delta", BigDecimal.class)).one();
    }

    @Override
    public Mono<Void> append(UUID owner, UUID id, UUID key, BigDecimal delta) {
        return db.sql("""
                INSERT INTO finance.goal_entry(owner_id,goal_id,request_key,delta) VALUES (:owner,:id,:key,:delta)
                """).bind("owner", owner).bind("id", id).bind("key", key).bind("delta", delta).then();
    }

    private Goal read(Readable row) {
        var plan = new Goal.Plan(row.get("name", String.class), row.get("description", String.class),
                row.get("target", BigDecimal.class), row.get("due_date", LocalDate.class));
        return new Goal(row.get("id", UUID.class), plan, row.get("reserved", BigDecimal.class));
    }
}
