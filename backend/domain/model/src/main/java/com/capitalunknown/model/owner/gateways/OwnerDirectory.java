package com.capitalunknown.model.owner.gateways;

import com.capitalunknown.model.owner.Owner;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface OwnerDirectory {
    Mono<Owner> profile(UUID id);
    Mono<Credentials> credentials(String email);

    record Credentials(UUID id, String hash) {
        @Override
        public String toString() {
            return "Credentials[redacted]";
        }
    }
}
