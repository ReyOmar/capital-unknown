package com.capitalunknown.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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

    static long version(JsonNode value) {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 1) {
            throw badRequest();
        }
        return value.longValue();
    }

    static LocalDate date(String value) {
        if (value == null) {
            return null;
        }
        try {
            if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || value.startsWith("0000")) {
                throw badRequest();
            }
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw badRequest();
        }
    }

    static BigDecimal decimal(String value) {
        if (value == null) {
            return null;
        }
        if (!value.matches("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?")) {
            throw badRequest();
        }
        return new BigDecimal(value);
    }

    static ResponseStatusException badRequest() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    static UUID owner(Principal user) {
        return UUID.fromString(user.getName());
    }
}
