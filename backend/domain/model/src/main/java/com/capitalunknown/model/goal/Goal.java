package com.capitalunknown.model.goal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

public record Goal(UUID id, Plan plan, BigDecimal reserved) {
    public enum Reason {
        INVALID_GOAL, INVALID_AMOUNT, INSUFFICIENT_AVAILABLE, INSUFFICIENT_RESERVED,
        RESOURCE_NOT_FOUND, IDEMPOTENCY_CONFLICT
    }

    public static final class Failure extends RuntimeException {
        private final Reason reason;

        public Failure(Reason reason) {
            super(reason.name());
            this.reason = reason;
        }

        public Reason reason() {
            return reason;
        }
    }

    public record Plan(String name, String description, BigDecimal target, LocalDate dueDate) {
        public Plan {
            name = name.strip();
            description = description.strip();
            if (name.isBlank() || name.codePointCount(0, name.length()) > 100
                    || description.codePointCount(0, description.length()) > 500
                    || name.indexOf(0) >= 0 || description.indexOf(0) >= 0) {
                throw new Failure(Reason.INVALID_GOAL);
            }
            target = positive(target);
        }
    }

    public static BigDecimal positive(BigDecimal amount) {
        if (amount.signum() <= 0 || amount.scale() < 0 || amount.scale() > 2
                || amount.precision() - amount.scale() > 17) {
            throw new Failure(Reason.INVALID_AMOUNT);
        }
        return amount.setScale(2);
    }

    public void validate(BigDecimal delta, BigDecimal available) {
        positive(delta.abs());
        if (delta.signum() > 0 && delta.compareTo(available) > 0) {
            throw new Failure(Reason.INSUFFICIENT_AVAILABLE);
        }
        if (reserved.add(delta).signum() < 0) {
            throw new Failure(Reason.INSUFFICIENT_RESERVED);
        }
    }

    public BigDecimal progress() {
        return reserved.movePointRight(2).divide(plan.target(), 2, RoundingMode.HALF_EVEN);
    }

    public String status(LocalDate today) {
        if (reserved.compareTo(plan.target()) >= 0) {
            return "REACHED";
        }
        return overdue(today) ? "OVERDUE" : "ACTIVE";
    }

    private boolean overdue(LocalDate today) {
        return plan.dueDate() != null && plan.dueDate().isBefore(today);
    }

    public Optional<BigDecimal> monthly(LocalDate today) {
        if (plan.dueDate() == null || overdue(today)) {
            return Optional.empty();
        }
        long count = ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(plan.dueDate())) + 1;
        return Optional.of(plan.target().subtract(reserved).max(BigDecimal.ZERO)
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_EVEN));
    }
}
