package com.capitalunknown.config;

import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UserDetailsRepositoryReactiveAuthenticationManager;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository;
import org.springframework.security.web.server.csrf.WebSessionServerCsrfTokenRepository;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Configuration
public class SecurityConfig {
    @Bean
    ReactiveAuthenticationManager authenticationManager(OwnerDirectory owners) {
        var manager = new UserDetailsRepositoryReactiveAuthenticationManager(email ->
                owners.credentials(email.strip().toLowerCase(Locale.ROOT))
                        .map(c -> User.withUsername(c.id().toString()).password(c.hash()).roles("OWNER").build()));
        manager.setPasswordEncoder(new BCryptPasswordEncoder(12));
        return manager;
    }

    @Bean
    WebSessionServerSecurityContextRepository contexts() {
        return new WebSessionServerSecurityContextRepository();
    }

    @Bean
    WebSessionServerCsrfTokenRepository tokens() {
        return new WebSessionServerCsrfTokenRepository();
    }

    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http, WebSessionServerSecurityContextRepository contexts,
                                    WebSessionServerCsrfTokenRepository tokens) {
        return http.securityContextRepository(contexts)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .requestCache(ServerHttpSecurity.RequestCacheSpec::disable)
                .csrf(c -> c.csrfTokenRepository(tokens).accessDeniedHandler((e, ex) -> reject(e, 403)))
                .exceptionHandling(c -> c.authenticationEntryPoint((e, ex) -> reject(e, 401))
                        .accessDeniedHandler((e, ex) -> reject(e, 403)))
                .authorizeExchange(a -> a
                        .pathMatchers(HttpMethod.GET, "/actuator/health/**", "/api/v1/auth/csrf").permitAll()
                        .pathMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .pathMatchers("/api/v1/users/me", "/api/v1/users/me/preferences", "/api/v1/auth/logout", "/api/v1/accounts/**",
                                "/api/v1/categories/**", "/api/v1/tags/**", "/api/v1/transactions/**",
                                "/api/v1/transfers", "/api/v1/dashboard", "/api/v1/reports",
                                "/api/v1/budgets", "/api/v1/goals/**", "/api/v1/recurring/**",
                                "/api/v1/exchange/**").authenticated()
                        .anyExchange().denyAll()).build();
    }

    private Mono<Void> reject(ServerWebExchange exchange, int status) {
        var response = exchange.getResponse();
        response.setRawStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        String message = status == 401 ? "UNAUTHORIZED" : "FORBIDDEN";
        String body = """
                {"type":"about:blank","status":%d,"title":"%s","code":"%s"}
                """.formatted(status, message, message);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }
}
