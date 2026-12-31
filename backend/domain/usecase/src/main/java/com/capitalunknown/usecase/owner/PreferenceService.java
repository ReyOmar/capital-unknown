package com.capitalunknown.usecase.owner;

import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.model.owner.Preferences;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import reactor.core.publisher.Mono;

import java.util.UUID;

public record PreferenceService(OwnerDirectory owners, CatalogGateway catalog) {
    public Mono<Preferences> save(UUID owner, UUID key, Preferences change) {
        var next = change.next();
        return catalog.locked(owner, () -> owners.preferenceReceipt(owner, key).map(saved -> {
            if (!saved.equals(next)) {
                throw new Preferences.Conflict(false);
            }
            return saved;
        }).switchIfEmpty(Mono.defer(() -> owners.profile(owner).flatMap(profile -> {
            if (profile.preferences().version() != change.version()) {
                return Mono.error(new Preferences.Conflict(true));
            }
            return owners.appendPreferences(owner, key, next);
        }))));
    }
}
