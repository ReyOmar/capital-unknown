package com.capitalunknown.model.budget;

import com.capitalunknown.model.catalog.Item;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

public record Budget(YearMonth month, UUID targetId, Item.Kind kind, BigDecimal limit, long version) {
    public enum Reason {
        INVALID_LIMIT, INVALID_TARGET, STALE_VERSION, IDEMPOTENCY_CONFLICT, RESOURCE_NOT_FOUND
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

    public record Change(YearMonth month, UUID targetId, BigDecimal limit, long version) {
        public Change {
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
            return new Budget(month, targetId, target.kind(), limit, currentVersion + 1);
        }

        public Budget replay(Budget saved) {
            if (!month.equals(saved.month()) || !targetId.equals(saved.targetId())
                    || !limit.equals(saved.limit()) || version != saved.version() - 1) {
                throw new Failure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved;
        }
    }
}
