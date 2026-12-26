package com.capitalunknown.model.catalog;

import com.capitalunknown.model.catalog.CatalogFailure.Reason;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public record Classification(UUID movement, long revision, Item.Kind kind, UUID category, List<UUID> tags) {
    public Classification {
        if (movement == null || revision < 1) {
            throw new CatalogFailure(Reason.INVALID_VERSION);
        }
        if (kind == null || kind == Item.Kind.TAG || category == null) {
            throw new CatalogFailure(Reason.INVALID_KIND);
        }
        if (tags == null || tags.stream().anyMatch(java.util.Objects::isNull)
                || new HashSet<>(tags).size() != tags.size()) {
            throw new CatalogFailure(Reason.INVALID_TAGS);
        }
        tags = List.copyOf(tags);
    }
}
