package com.capitalunknown.usecase.movement;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.movement.MovementFailure.Reason;
import com.capitalunknown.model.movement.gateways.ExchangeGateway;
import com.capitalunknown.model.movement.gateways.ExchangeGateway.Receipt;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public record ExchangeService(ExchangeGateway exchange, AccountGateway accounts, CatalogGateway catalog,
                              OwnerDirectory owners, MovementUseCases movements, Clock clock) {
    public record Source(String content, List<List<String>> rows) {}
    public record Review(int row, Movement entry, String error, boolean duplicate) {}
    public record Preview(String fingerprint, List<Review> rows) {}

    public Mono<Preview> preview(UUID owner, Source source) {
        return owners.profile(owner).flatMap(profile -> accounts.list(owner, false).collectList()
                .flatMap(active -> catalog.list(owner, false, false).collectList().flatMap(items -> {
                    var now = clock.instant();
                    var today = now.atZone(ZoneId.of(profile.timeZone())).toLocalDate();
                    var parser = new Validator(active, items, today, now);
                    var rows = java.util.stream.IntStream.range(0, source.rows().size())
                            .mapToObj(i -> parser.review(i + 2, source.rows().get(i))).toList();
                    return Flux.fromIterable(rows).concatMap(row -> checkDuplicate(owner, row, rows))
                            .collectList().map(checked -> new Preview(fingerprint(source.content(), checked), checked));
                })));
    }

    private Mono<Review> checkDuplicate(UUID owner, Review row, List<Review> rows) {
        if (row.entry() == null) {
            return Mono.just(row);
        }
        var entry = row.entry();
        boolean repeated = rows.stream().anyMatch(other -> other.row() != row.row() && other.entry() != null
                && other.entry().accountId().equals(entry.accountId())
                && other.entry().details().effectiveDate().equals(entry.details().effectiveDate())
                && other.entry().details().amount().equals(entry.details().amount())
                && other.entry().details().description().equals(entry.details().description()));
        return (repeated ? Mono.just(true) : exchange.duplicate(owner, entry))
                .map(found -> new Review(row.row(), entry, null, found));
    }

    // Bind the file to resolved IDs and warnings, never to newly generated movement IDs or timestamps.
    private String fingerprint(String content, List<Review> rows) {
        var state = new StringBuilder(digest(content));
        for (Review row : rows) {
            state.append('|').append(row.error()).append('|').append(row.duplicate());
            if (row.entry() != null) {
                var entry = row.entry();
                state.append(entry.accountId()).append(entry.details().categoryId()).append(entry.details().destinationId());
            }
        }
        return digest(state.toString());
    }

    private String digest(String input) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }

    public Mono<Integer> confirm(UUID owner, UUID key, Source source, String preview, Set<Integer> selected) {
        if (selected.isEmpty() || selected.stream().anyMatch(row -> row < 2 || row > source.rows().size() + 1)) {
            return Mono.error(new MovementFailure(Reason.INVALID_DETAILS));
        }
        String intent = digest(digest(source.content()) + preview + selected.stream().sorted().toList());
        return catalog.locked(owner, () -> exchange.receipt(owner, key).map(saved -> {
            if (!saved.fingerprint().equals(intent)) {
                throw new MovementFailure(Reason.IDEMPOTENCY_CONFLICT);
            }
            return saved;
        }).switchIfEmpty(Mono.defer(() -> preview(owner, source).flatMap(current -> {
            if (!current.fingerprint().equals(preview)) {
                return Mono.error(new MovementFailure(Reason.STALE_VERSION));
            }
            var chosen = current.rows().stream().filter(row -> selected.contains(row.row())).toList();
            if (chosen.stream().anyMatch(row -> row.entry() == null)) {
                return Mono.error(new MovementFailure(Reason.INVALID_DETAILS));
            }
            return Flux.fromIterable(chosen).concatMap(row -> movements.importEntry(owner, row.entry()))
                    .then(exchange.save(owner, key, new Receipt(intent, chosen.size())));
        })))).map(Receipt::imported);
    }

    private record Validator(List<Account> accounts, List<Item> categories, LocalDate today, Instant now) {
        private Review review(int row, List<String> fields) {
            if (fields.size() != 8) {
                return new Review(row, null, "COLUMNS", false);
            }
            try {
                var date = LocalDate.parse(fields.get(0).strip());
                if (date.getYear() < 1 || date.getYear() > 9999) {
                    return new Review(row, null, "DATE", false);
                }
                var kind = switch (fields.get(1).strip().toLowerCase(Locale.ROOT)) {
                    case "ingreso" -> Movement.Kind.INCOME;
                    case "gasto" -> Movement.Kind.EXPENSE;
                    case "transferencia" -> Movement.Kind.TRANSFER;
                    default -> null;
                };
                if (kind == null) {
                    return new Review(row, null, "KIND", false);
                }
                var amount = fields.get(5).strip().replace(',', '.');
                if (!amount.matches("(0|[1-9][0-9]{0,16})(\\.[0-9]{1,2})?")) {
                    return new Review(row, null, "INVALID_AMOUNT", false);
                }
                var account = account(fields.get(2).strip());
                boolean transfer = kind == Movement.Kind.TRANSFER;
                if (transfer != fields.get(3).isBlank() || transfer == fields.get(4).isBlank()) {
                    return new Review(row, null, "CLASSIFICATION", false);
                }
                var destination = transfer ? account(fields.get(4).strip()) : null;
                var category = transfer ? null : category(fields.get(3).strip(), kind);
                if (!transfer && category == null) {
                    return new Review(row, null, "CATEGORY", false);
                }
                var details = new Movement.Details(new BigDecimal(amount), date, fields.get(6),
                        fields.get(7).isEmpty() ? null : fields.get(7), category, List.of(),
                        transfer ? destination.id() : null);
                var entry = transfer ? Movement.transfer(account.id(), details, now)
                        : Movement.record(account.id(), Item.Kind.valueOf(kind.name()), details, now);
                entry.validate(account, null, today);
                if (transfer) {
                    entry.validateDestination(destination, null);
                }
                return new Review(row, entry, null, false);
            } catch (DateTimeParseException invalid) {
                return new Review(row, null, "DATE", false);
            } catch (MovementFailure invalid) {
                return new Review(row, null, invalid.reason().name(), false);
            }
        }

        private Account account(String value) {
            var matches = accounts.stream().filter(a -> a.name().equals(value) || a.id().toString().equals(value)).toList();
            if (matches.size() != 1) {
                throw new MovementFailure(Reason.INVALID_ACCOUNT);
            }
            return matches.getFirst();
        }

        private UUID category(String value, Movement.Kind kind) {
            var matches = categories.stream().filter(c -> c.kind().name().equals(kind.name()))
                    .filter(c -> c.style().name().equals(value) || c.id().toString().equals(value)).toList();
            return matches.size() == 1 ? matches.getFirst().id() : null;
        }
    }
}
