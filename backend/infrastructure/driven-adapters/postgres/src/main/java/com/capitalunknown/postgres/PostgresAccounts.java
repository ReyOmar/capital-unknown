package com.capitalunknown.postgres;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.AccountFailure;
import com.capitalunknown.model.account.AccountFailure.Reason;
import com.capitalunknown.model.account.gateways.AccountGateway;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

@Repository
public class PostgresAccounts implements AccountGateway {
    private final DatabaseClient db;
    private final TransactionalOperator transactions;

    public PostgresAccounts(DatabaseClient db, ReactiveTransactionManager manager) {
        this.db = db;
        this.transactions = TransactionalOperator.create(manager);
    }

    @Override
    public Flux<Account> list(UUID owner, boolean archived) {
        return db.sql("""
                SELECT * FROM finance.account_balance WHERE owner_id=:owner AND archived=:archived ORDER BY created_at, id
                """).bind("owner", owner).bind("archived", archived).map(this::read).all();
    }

    @Override
    public Mono<Account> find(UUID owner, UUID id) {
        return db.sql("SELECT * FROM finance.account_balance WHERE owner_id=:owner AND id=:id")
                .bind("owner", owner).bind("id", id).map(this::read).one();
    }

    @Override
    public Mono<Account> insert(Account account) {
        return db.sql("""
                INSERT INTO finance.account(owner_id,id,name,kind,currency,signed_opening,created_at)
                VALUES (:owner,:id,:name,:kind,:currency,:opening,:created) RETURNING *, signed_opening AS balance
                """).bind("owner", account.ownerId()).bind("id", account.id()).bind("name", account.name())
                .bind("kind", account.kind().name()).bind("currency", account.currency())
                .bind("opening", account.signedOpening()).bind("created", account.createdAt())
                .map(this::read).one();
    }

    @Override
    public Mono<Account> update(Account account) {
        return db.sql("""
                UPDATE finance.account SET name=:name, archived=:archived, version=version+1
                WHERE owner_id=:owner AND id=:id AND version=:previous AND NOT archived RETURNING *, :balance AS balance
                """).bind("owner", account.ownerId()).bind("id", account.id()).bind("name", account.name())
                .bind("archived", account.archived()).bind("previous", account.version() - 1)
                .bind("balance", account.balance())
                .map(this::read).one().switchIfEmpty(Mono.error(new AccountFailure(Reason.STALE_VERSION)));
    }

    @Override
    public Mono<Account> write(Intent intent, Supplier<Mono<Account>> change) {
        return transactions.execute(status ->
                db.sql("SELECT id FROM finance.owner WHERE id=:owner FOR UPDATE")
                        .bind("owner", intent.owner()).map(row -> row.get("id", UUID.class)).one()
                        .switchIfEmpty(Mono.error(new AccountFailure(Reason.NOT_FOUND)))
                        .then(replay(intent))
                        .switchIfEmpty(Mono.defer(change).flatMap(account -> remember(intent, account)))
        ).single();
    }

    private Mono<Account> replay(Intent intent) {
        // Opening, kind, currency and creation time are immutable. Replay the original editable fields.
        return db.sql("""
                SELECT a.owner_id,a.id,a.kind,a.currency,a.signed_opening,a.created_at,
                       r.name,r.archived,r.version,r.payload,r.balance
                FROM finance.account_receipt r JOIN finance.account a
                  ON a.owner_id=r.owner_id AND a.id=r.account_id
                WHERE r.owner_id=:owner AND r.operation=:operation AND r.request_key=:key
                """).bind("owner", intent.owner()).bind("operation", intent.operation()).bind("key", intent.key())
                .map(row -> {
                    if (!intent.payload().equals(row.get("payload", String.class))) {
                        throw new AccountFailure(Reason.KEY_REUSED);
                    }
                    return read(row);
                }).one();
    }

    private Mono<Account> remember(Intent intent, Account account) {
        return db.sql("""
                INSERT INTO finance.account_receipt(owner_id,operation,request_key,payload,account_id,name,archived,version,balance)
                VALUES (:owner,:operation,:key,:payload,:id,:name,:archived,:version,:balance)
                """).bind("owner", intent.owner()).bind("operation", intent.operation()).bind("key", intent.key())
                .bind("payload", intent.payload()).bind("id", account.id()).bind("name", account.name())
                .bind("archived", account.archived()).bind("version", account.version())
                .bind("balance", account.balance()).fetch().rowsUpdated()
                .thenReturn(account);
    }

    private Account read(Readable row) {
        return new Account(row.get("owner_id", UUID.class), row.get("id", UUID.class), row.get("name", String.class),
                Account.Kind.valueOf(row.get("kind", String.class)), row.get("currency", String.class),
                row.get("signed_opening", BigDecimal.class), row.get("archived", Boolean.class),
                row.get("version", Long.class), row.get("created_at", Instant.class), row.get("balance", BigDecimal.class));
    }
}
