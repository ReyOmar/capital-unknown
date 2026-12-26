package com.capitalunknown.model.catalog;

public class CatalogFailure extends RuntimeException {
    public enum Reason {
        INVALID_NAME, INVALID_ICON, INVALID_COLOR, INVALID_KIND, INVALID_VERSION, INVALID_TAGS,
        RESOURCE_NOT_FOUND, STALE_VERSION, ARCHIVED, IDEMPOTENCY_CONFLICT
    }

    private final Reason reason;

    public CatalogFailure(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
