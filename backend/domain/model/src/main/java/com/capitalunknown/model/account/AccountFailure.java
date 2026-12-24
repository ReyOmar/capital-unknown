package com.capitalunknown.model.account;

public class AccountFailure extends RuntimeException {
    public enum Reason {
        INVALID_NAME, INVALID_OPENING, INVALID_CURRENCY, INVALID_KIND, INVALID_VERSION,
        NOT_FOUND, STALE_VERSION, ARCHIVED, KEY_REUSED
    }

    private final Reason reason;

    public AccountFailure(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
