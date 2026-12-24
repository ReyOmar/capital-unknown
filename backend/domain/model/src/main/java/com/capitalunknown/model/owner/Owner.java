package com.capitalunknown.model.owner;

import java.util.UUID;

public record Owner(UUID id, String name, String email, String currency, String timeZone) {
}
