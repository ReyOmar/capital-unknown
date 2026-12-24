package com.capitalunknown.security;

import com.capitalunknown.model.owner.Owner;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.security.web.server.csrf.WebSessionServerCsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class SessionController {
    private final ReactiveAuthenticationManager manager;
    private final WebSessionServerSecurityContextRepository contexts;
    private final WebSessionServerCsrfTokenRepository tokens;
    private final OwnerDirectory owners;

    public SessionController(ReactiveAuthenticationManager manager, WebSessionServerSecurityContextRepository contexts,
                             WebSessionServerCsrfTokenRepository tokens, OwnerDirectory owners) {
        this.manager = manager;
        this.contexts = contexts;
        this.tokens = tokens;
        this.owners = owners;
    }

    public record Login(String email, String password) {
        @Override
        public String toString() {
            return "Login[redacted]";
        }
    }

    @GetMapping("/auth/csrf")
    Mono<Map<String, String>> csrf(ServerWebExchange exchange) {
        Mono<CsrfToken> token = exchange.getRequiredAttribute(CsrfToken.class.getName());
        return token.map(t -> Map.of("token", t.getToken()));
    }

    @PostMapping("/auth/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    Mono<Void> login(@RequestBody Login login, ServerWebExchange exchange) {
        if (login.email() == null || login.email().isBlank() || login.email().length() > 254
                || login.password() == null || login.password().isEmpty()
                || login.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(login.email(), login.password()))
                .onErrorMap(AuthenticationException.class, e -> new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED)))
                .flatMap(a -> contexts.save(exchange, new SecurityContextImpl(a)))
                .then(Mono.defer(() -> tokens.saveToken(exchange, null)));
    }

    @GetMapping("/users/me")
    Mono<Owner> profile(Principal principal) {
        return owners.profile(UUID.fromString(principal.getName()))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED)));
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    Mono<Void> logout(WebSession session) {
        return session.invalidate();
    }
}
