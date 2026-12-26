package com.capitalunknown.model.movement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record Search(UUID account, UUID category, List<UUID> tags, String query, LocalDate from, LocalDate to,
                     BigDecimal min, BigDecimal max, Movement.Status status, int page, int size, boolean ascending) {
    public Search {
        tags = List.copyOf(tags);
        if (page < 0 || size < 1 || size > 100 || (from != null && to != null && from.isAfter(to))
                || (min != null && max != null && min.compareTo(max) > 0)
                || (query != null && (query.isBlank() || query.indexOf(0) >= 0
                || query.codePointCount(0, query.length()) > 150))) {
            throw new MovementFailure(MovementFailure.Reason.INVALID_FILTER);
        }
    }

    public record Page(List<Movement> items, long total) {}
}
