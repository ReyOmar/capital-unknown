package com.capitalunknown.postgres;

import com.capitalunknown.model.owner.Owner;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
public class PostgresOwners implements OwnerDirectory {
    private final DatabaseClient db;

    public PostgresOwners(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Owner> profile(UUID id) {
        return db.sql("SELECT display_name, email, currency, time_zone FROM finance.owner WHERE id=:id")
                .bind("id", id)
                .map(row -> new Owner(id, row.get("display_name", String.class), row.get("email", String.class),
                        row.get("currency", String.class), row.get("time_zone", String.class))).one();
    }

    @Override
    public Mono<Credentials> credentials(String email) {
        return db.sql("SELECT id, password_hash FROM finance.owner WHERE email=:email")
                .bind("email", email)
                .map(row -> new Credentials(row.get("id", UUID.class), row.get("password_hash", String.class))).one();
    }
}
