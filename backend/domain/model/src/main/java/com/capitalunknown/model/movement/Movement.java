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

public record Movement(UUID id, UUID accountId, Item.Kind kind, Details details, long version,
                       Status status, Instant createdAt, Instant updatedAt) {
    public enum Status {
        POSTED, VOIDED
    }

    public record Details(BigDecimal amount, LocalDate effectiveDate, String description, String notes,
                          UUID categoryId, List<UUID> tagIds) {
        public Details {
            if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.scale() < 0
                    || amount.precision() - amount.scale() > 17) {
                throw new MovementFailure(Reason.INVALID_AMOUNT);
            }
            if (effectiveDate == null || description == null || description.isBlank() || invalid(description, 150)
                    || (notes != null && invalid(notes, 1000)) || categoryId == null || tagIds == null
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
        if (kind != Item.Kind.INCOME && kind != Item.Kind.EXPENSE) {
            throw new MovementFailure(Reason.INVALID_DETAILS);
        }
        var time = now.truncatedTo(ChronoUnit.MICROS);
        return new Movement(UUID.randomUUID(), accountId, kind, details, 1, Status.POSTED, time, time);
    }

    public Movement revise(long expected, Details replacement, Instant now) {
        if (expected != version) {
            throw new MovementFailure(Reason.STALE_VERSION);
        }
        if (status == Status.VOIDED) {
            throw new MovementFailure(Reason.ALREADY_VOIDED);
        }
        boolean voiding = replacement == null;
        return new Movement(id, accountId, kind, voiding ? details : replacement, version + 1,
                voiding ? Status.VOIDED : Status.POSTED, createdAt, now.truncatedTo(ChronoUnit.MICROS));
    }

    public BigDecimal effect() {
        if (status == Status.VOIDED) {
            return BigDecimal.ZERO;
        }
        return kind == Item.Kind.INCOME ? details.amount() : details.amount().negate();
    }

    public void validate(Account account, Movement previous, LocalDate today) {
        if (status == Status.POSTED) {
            if (account.archived() || (kind == Item.Kind.INCOME && account.kind() == Account.Kind.CREDIT_CARD)) {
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
