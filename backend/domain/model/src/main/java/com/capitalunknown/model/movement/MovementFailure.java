package com.capitalunknown.model.movement;

public class MovementFailure extends RuntimeException {
    public enum Reason {
        RESOURCE_NOT_FOUND, INVALID_AMOUNT, INVALID_DETAILS, FUTURE_DATE, INVALID_ACCOUNT,
        OVERPAYMENT, INVALID_FILTER, STALE_VERSION, ALREADY_VOIDED, BALANCE_LIMIT, IDEMPOTENCY_CONFLICT
    }

    private final Reason reason;

    public MovementFailure(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
