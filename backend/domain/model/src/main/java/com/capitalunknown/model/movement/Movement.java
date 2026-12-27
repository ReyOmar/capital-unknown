package com.capitalunknown.model.movement;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.movement.MovementFailure.Reason;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record Movement(UUID id, UUID accountId, Kind kind, Details details, long version,
                       Status status, Instant createdAt, Instant updatedAt) {
    public enum Kind { INCOME, EXPENSE, TRANSFER }

    public enum Status {
        POSTED, VOIDED
    }

    public record Details(BigDecimal amount, LocalDate effectiveDate, String description, String notes,
                          UUID categoryId, List<UUID> tagIds, UUID destinationId) {
        public Details(BigDecimal amount, LocalDate effectiveDate, String description, String notes,
                       UUID categoryId, List<UUID> tagIds) {
            this(amount, effectiveDate, description, notes, categoryId, tagIds, null);
        }

        public Details {
            if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.scale() < 0
                    || amount.precision() - amount.scale() > 17) {
                throw new MovementFailure(Reason.INVALID_AMOUNT);
            }
            if (effectiveDate == null || description == null || description.isBlank() || invalid(description, 150)
                    || (notes != null && invalid(notes, 1000)) || (categoryId == null) == (destinationId == null)
                    || tagIds == null || (destinationId != null && !tagIds.isEmpty())
                    || tagIds.stream().distinct().count() != tagIds.size()) {
                throw new MovementFailure(Reason.INVALID_DETAILS);
            }
            description = description.strip();
            amount = amount.setScale(2);
            tagIds = tagIds.stream().sorted(Comparator.comparing(UUID::toString)).toList();
        }

        private static boolean invalid(String text, int limit) {
            return text.indexOf(0) >= 0 || text.codePointCount(0, text.length()) > limit;
        }
    }

    public static Movement record(UUID accountId, Item.Kind kind, Details details, Instant now) {
        if ((kind != Item.Kind.INCOME && kind != Item.Kind.EXPENSE) || details.destinationId() != null) {
            throw new MovementFailure(Reason.INVALID_DETAILS);
        }
        var time = now.truncatedTo(ChronoUnit.MICROS);
        return new Movement(UUID.randomUUID(), accountId, Kind.valueOf(kind.name()), details, 1, Status.POSTED, time, time);
    }

    public static Movement transfer(UUID source, Details details, Instant now) {
        if (details.destinationId() == null || details.destinationId().equals(source)) {
            throw new MovementFailure(Reason.INVALID_ACCOUNT);
        }
        var time = now.truncatedTo(ChronoUnit.MICROS);
        return new Movement(UUID.randomUUID(), source, Kind.TRANSFER, details, 1, Status.POSTED, time, time);
    }

    public void validateDestination(Account target, Movement previous) {
        if (!target.id().equals(details.destinationId()) || (status == Status.POSTED && target.archived())) {
            throw new MovementFailure(Reason.INVALID_ACCOUNT);
        }
        var balance = target.balance().add(previous == null ? BigDecimal.ZERO : previous.effect()).subtract(effect());
        if (balance.precision() > 19) {
            throw new MovementFailure(Reason.BALANCE_LIMIT);
        }
        if (status == Status.POSTED && target.kind() == Account.Kind.CREDIT_CARD && balance.signum() > 0) {
            throw new MovementFailure(Reason.OVERPAYMENT);
        }
    }

    public Movement revise(long expected, Details replacement, Instant now) {
        if (expected != version) {
            throw new MovementFailure(Reason.STALE_VERSION);
        }
        if (status == Status.VOIDED) {
            throw new MovementFailure(Reason.ALREADY_VOIDED);
        }
        boolean voiding = replacement == null;
        if (!voiding && (kind == Kind.TRANSFER || replacement.destinationId() != null)) {
            throw new MovementFailure(Reason.INVALID_DETAILS);
        }
        return new Movement(id, accountId, kind, voiding ? details : replacement, version + 1,
                voiding ? Status.VOIDED : Status.POSTED, createdAt, now.truncatedTo(ChronoUnit.MICROS));
    }

    public BigDecimal effect() {
        if (status == Status.VOIDED) {
            return BigDecimal.ZERO;
        }
        return kind == Kind.INCOME ? details.amount() : details.amount().negate();
    }

    public void validate(Account account, Movement previous, LocalDate today) {
        if (status == Status.POSTED) {
            if (account.archived() || (kind != Kind.EXPENSE && account.kind() == Account.Kind.CREDIT_CARD)) {
                throw new MovementFailure(Reason.INVALID_ACCOUNT);
            }
            if (details.effectiveDate().isAfter(today)) {
                throw new MovementFailure(Reason.FUTURE_DATE);
            }
        }
        var balance = account.balance().subtract(previous == null ? BigDecimal.ZERO : previous.effect()).add(effect());
        if (balance.precision() > 19) {
            throw new MovementFailure(Reason.BALANCE_LIMIT);
        }
    }
}
