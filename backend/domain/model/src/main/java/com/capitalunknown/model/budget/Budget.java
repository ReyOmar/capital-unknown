package com.capitalunknown.model.budget;

import com.capitalunknown.model.catalog.Item;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

public record Budget(YearMonth month, UUID targetId, Item.Kind kind, BigDecimal limit, long version, int threshold) {
    public record Progress(Budget budget, BigDecimal spent, BigDecimal previous) {
        public BigDecimal remaining() {
            return budget.limit().subtract(spent);
        }

        public BigDecimal percent() {
            return spent.movePointRight(2).divide(budget.limit(), 2, java.math.RoundingMode.HALF_EVEN);
        }

        public String status() {
            int comparison = spent.compareTo(budget.limit());
            if (comparison >= 0) {
                return comparison == 0 ? "AT_LIMIT" : "EXCEEDED";
            }
            var boundary = budget.limit().multiply(BigDecimal.valueOf(budget.threshold()));
            return spent.movePointRight(2).compareTo(boundary) >= 0 ? "WARNING" : "BELOW";
        }
    }

    public enum Reason {
        INVALID_THRESHOLD, INVALID_LIMIT, INVALID_TARGET, STALE_VERSION, IDEMPOTENCY_CONFLICT, RESOURCE_NOT_FOUND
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

    public record Change(YearMonth month, UUID targetId, BigDecimal limit, long version, int threshold) {
        public Change(YearMonth month, UUID targetId, BigDecimal limit, long version) {
            this(month, targetId, limit, version, 80);
        }

        public Change {
            if (threshold < 1 || threshold > 100) {
                throw new Failure(Reason.INVALID_THRESHOLD);
            }
            if (limit.signum() <= 0 || limit.scale() < 0 || limit.scale() > 2
                    || limit.precision() - limit.scale() > 17) {
                throw new Failure(Reason.INVALID_LIMIT);
            }
            limit = limit.setScale(2);
        }

        public Budget apply(Item target, long currentVersion) {
            if (!targetId.equals(target.id()) || target.archived() || target.kind() == Item.Kind.INCOME) {
                throw new Failure(Reason.INVALID_TARGET);
            }
            if (currentVersion != version) {
                throw new Failure(Reason.STALE_VERSION);
            }
            return new Budget(month, targetId, target.kind(), limit, currentVersion + 1, threshold);
        }

        public Budget replay(Budget saved) {
            if (!month.equals(saved.month()) || !targetId.equals(saved.targetId())
                    || threshold != saved.threshold() || !limit.equals(saved.limit()) || version != saved.version() - 1) {
                throw new Failure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved;
        }
    }
}
