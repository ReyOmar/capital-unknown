package com.capitalunknown.model.account;

import com.capitalunknown.model.account.AccountFailure.Reason;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record Account(UUID ownerId, UUID id, String name, Kind kind, String currency, BigDecimal signedOpening,
                      boolean archived, long version, Instant createdAt, BigDecimal balance) {
    private static final Pattern MAGNITUDE = Pattern.compile("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?");

    public enum Kind {
        CASH, SAVINGS, CHECKING, WALLET, CREDIT_CARD, OTHER
    }

    public Account {
        Objects.requireNonNull(id);
        Objects.requireNonNull(ownerId);
        Objects.requireNonNull(createdAt);
        name = normalize(name);
        if (!"COP".equals(currency)) {
            throw new AccountFailure(Reason.INVALID_CURRENCY);
        }
        if (kind == null) {
            throw new AccountFailure(Reason.INVALID_KIND);
        }
        if (signedOpening == null || signedOpening.scale() > 2 || signedOpening.scale() < 0
                || signedOpening.precision() - signedOpening.scale() > 17
                || (kind == Kind.CREDIT_CARD ? signedOpening.signum() > 0 : signedOpening.signum() < 0)) {
            throw new AccountFailure(Reason.INVALID_OPENING);
        }
        signedOpening = signedOpening.setScale(2);
        balance = balance.setScale(2);
        validateVersion(version);
    }

    public static Account open(UUID owner, String name, Kind kind, String currency, String opening) {
        if (opening == null || !MAGNITUDE.matcher(opening).matches()) {
            throw new AccountFailure(Reason.INVALID_OPENING);
        }
        var amount = new BigDecimal(opening);
        var signed = kind == Kind.CREDIT_CARD ? amount.negate() : amount;
        return new Account(owner, UUID.randomUUID(), name, kind, currency, signed, false, 1,
                Instant.now().truncatedTo(ChronoUnit.MICROS), signed);
    }

    private static String normalize(String name) {
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) > 150 || name.indexOf(0) >= 0) {
            throw new AccountFailure(Reason.INVALID_NAME);
        }
        return name.strip();
    }

    private static void validateVersion(long version) {
        if (version < 1) {
            throw new AccountFailure(Reason.INVALID_VERSION);
        }
    }

    public record Edit(String name, boolean archived, long version) {
        public Edit {
            name = normalize(name);
            validateVersion(version);
        }
    }

    public Account edit(Edit change) {
        if (version != change.version()) {
            throw new AccountFailure(Reason.STALE_VERSION);
        }
        if (archived) {
            throw new AccountFailure(Reason.ARCHIVED);
        }
        return new Account(ownerId, id, change.name(), kind, currency, signedOpening,
                change.archived(), version + 1, createdAt, balance);
    }
}
