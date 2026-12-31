package com.capitalunknown.model.owner;

import java.util.UUID;

public record Owner(UUID id, String name, String email, String currency, String timeZone, Preferences preferences) {
    public Owner(UUID id, String name, String email, String currency, String timeZone) {
        this(id, name, email, currency, timeZone, Preferences.defaults());
    }
}
