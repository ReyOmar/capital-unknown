package com.capitalunknown.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.security.Principal;
import java.util.UUID;

final class RequestFields {
    private RequestFields() {}

    static String text(JsonNode value) {
        if (value == null || !value.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return value.stringValue();
    }

    static UUID uuid(String value) {
        try {
            UUID id = UUID.fromString(value);
            if (id.toString().equalsIgnoreCase(value)) {
                return id;
            }
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    static UUID owner(Principal user) {
        return UUID.fromString(user.getName());
    }
}
