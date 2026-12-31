package com.capitalunknown.model.owner.gateways;

import com.capitalunknown.model.owner.Owner;
import com.capitalunknown.model.owner.Preferences;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface OwnerDirectory {
    Mono<Owner> profile(UUID id);
    Mono<Preferences> preferenceReceipt(UUID owner, UUID key);
    Mono<Preferences> appendPreferences(UUID owner, UUID key, Preferences preferences);
    Mono<Credentials> credentials(String email);

    record Credentials(UUID id, String hash) {
        @Override
        public String toString() {
            return "Credentials[redacted]";
        }
    }
}
