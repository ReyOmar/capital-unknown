package com.capitalunknown.api;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.usecase.account.AccountUseCases;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.security.Principal;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {
    private final AccountUseCases accounts;

    public AccountController(AccountUseCases accounts) {
        this.accounts = accounts;
    }

    public record NewAccount(JsonNode name, JsonNode kind, JsonNode currency, JsonNode opening) {}
    public record EditAccount(JsonNode name, JsonNode archived, JsonNode version) {}
    public record View(UUID id, String name, Account.Kind kind, String currency, boolean archived, long version,
                       String signedOpening, String balance, Instant createdAt) {
        static View from(Account account) {
            // Until movements are introduced the only balance effect is the opening.
            String opening = account.signedOpening().toPlainString();
            return new View(account.id(), account.name(), account.kind(), account.currency(), account.archived(),
                    account.version(), opening, opening, account.createdAt());
        }
    }

    @GetMapping
    Flux<View> list(Principal user, @RequestParam(name = "archived", defaultValue = "false") String archived) {
        if (!"true".equals(archived) && !"false".equals(archived)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return accounts.list(owner(user), Boolean.parseBoolean(archived)).map(View::from);
    }

    @GetMapping("/{id}")
    Mono<View> get(Principal user, @PathVariable("id") String id) {
        return accounts.get(owner(user), uuid(id)).map(View::from);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Mono<View> create(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody NewAccount body) {
        Account.Kind kind;
        try {
            kind = Account.Kind.valueOf(text(body.kind()));
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return accounts.open(owner(user), uuid(key), text(body.name()), kind, text(body.currency()),
                text(body.opening())).map(View::from);
    }

    @PatchMapping("/{id}")
    Mono<View> edit(Principal user, @PathVariable("id") String id, @RequestHeader("Idempotency-Key") String key,
                    @RequestBody EditAccount body) {
        if (body.archived() == null || !body.archived().isBoolean() || body.version() == null
                || !body.version().isIntegralNumber() || !body.version().canConvertToLong()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return accounts.edit(owner(user), uuid(id), uuid(key), text(body.name()), body.archived().booleanValue(),
                body.version().longValue()).map(View::from);
    }

    private static String text(JsonNode value) {
        if (value == null || !value.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return value.stringValue();
    }

    private static UUID uuid(String value) {
        try {
            UUID id = UUID.fromString(value);
            if (id.toString().equalsIgnoreCase(value)) {
                return id;
            }
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private static UUID owner(Principal user) {
        return UUID.fromString(user.getName());
    }
}
