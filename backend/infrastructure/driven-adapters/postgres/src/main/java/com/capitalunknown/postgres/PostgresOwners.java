package com.capitalunknown.postgres;

import com.capitalunknown.model.owner.Owner;
import com.capitalunknown.model.owner.Preferences;
import io.r2dbc.spi.Readable;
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
        return db.sql("""
                SELECT o.display_name,o.email,o.currency,o.time_zone,p.*
                FROM finance.owner o LEFT JOIN LATERAL (
                    SELECT * FROM finance.preferences WHERE owner_id=o.id ORDER BY version DESC LIMIT 1
                ) p ON true WHERE o.id=:id
                """)
                .bind("id", id)
                .map(row -> new Owner(id, row.get("display_name", String.class), row.get("email", String.class),
                        row.get("currency", String.class), row.get("time_zone", String.class), read(row))).one();
    }

    private Preferences read(Readable row) {
        var version = row.get("version", Long.class);
        if (version == null) {
            return Preferences.defaults();
        }
        return new Preferences(Preferences.Theme.valueOf(row.get("theme", String.class)),
                Preferences.Size.valueOf(row.get("text_size", String.class)), row.get("contrast", Boolean.class),
                row.get("reduced_motion", Boolean.class), row.get("privacy", Boolean.class), version);
    }

    @Override
    public Mono<Preferences> preferenceReceipt(UUID owner, UUID key) {
        return db.sql("SELECT * FROM finance.preferences WHERE owner_id=:owner AND request_key=:key")
                .bind("owner", owner).bind("key", key).map(this::read).one();
    }

    @Override
    public Mono<Preferences> appendPreferences(UUID owner, UUID key, Preferences preferences) {
        return db.sql("""
                INSERT INTO finance.preferences(owner_id,request_key,version,theme,text_size,contrast,reduced_motion,privacy)
                VALUES (:owner,:key,:version,:theme,:size,:contrast,:motion,:privacy)
                """).bind("owner", owner).bind("key", key).bind("version", preferences.version())
                .bind("theme", preferences.theme().name()).bind("size", preferences.textSize().name())
                .bind("contrast", preferences.contrast()).bind("motion", preferences.reducedMotion())
                .bind("privacy", preferences.privacy()).then().thenReturn(preferences);
    }

    @Override
    public Mono<Credentials> credentials(String email) {
        return db.sql("SELECT id, password_hash FROM finance.owner WHERE email=:email")
                .bind("email", email)
                .map(row -> new Credentials(row.get("id", UUID.class), row.get("password_hash", String.class))).one();
    }
}
