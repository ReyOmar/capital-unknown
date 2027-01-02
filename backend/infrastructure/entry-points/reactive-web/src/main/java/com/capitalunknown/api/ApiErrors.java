package com.capitalunknown.api;

import com.capitalunknown.model.account.AccountFailure;
import com.capitalunknown.model.owner.Preferences;
import com.capitalunknown.model.budget.Budget;
import com.capitalunknown.model.goal.Goal;
import com.capitalunknown.model.catalog.CatalogFailure;
import com.capitalunknown.model.movement.MovementFailure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class ApiErrors {
    private static final Logger LOG = LoggerFactory.getLogger(ApiErrors.class);

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, Object>> http(ResponseStatusException exception) {
        var status = HttpStatus.valueOf(exception.getStatusCode().value());
        return problem(status, status.name());
    }

    @ExceptionHandler(Preferences.Conflict.class)
    ResponseEntity<Map<String, Object>> preferenceConflict(Preferences.Conflict conflict) {
        return problem(HttpStatus.CONFLICT, conflict.reason().name());
    }

    @ExceptionHandler(Goal.Failure.class)
    ResponseEntity<Map<String, Object>> goal(Goal.Failure failure) {
        var status = switch (failure.reason()) {
            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case IDEMPOTENCY_CONFLICT -> HttpStatus.CONFLICT;
            default -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return problem(status, failure.reason().name());
    }

    @ExceptionHandler(Budget.Failure.class)
    ResponseEntity<Map<String, Object>> budget(Budget.Failure failure) {
        var status = switch (failure.reason()) {
            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case STALE_VERSION, IDEMPOTENCY_CONFLICT -> HttpStatus.CONFLICT;
            case INVALID_THRESHOLD, INVALID_LIMIT, INVALID_TARGET -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return problem(status, failure.reason().name());
    }

    @ExceptionHandler(MovementFailure.class)
    ResponseEntity<Map<String, Object>> movement(MovementFailure failure) {
        var status = switch (failure.reason()) {
            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case STALE_VERSION, ALREADY_VOIDED, IDEMPOTENCY_CONFLICT -> HttpStatus.CONFLICT;
            case INVALID_FILTER -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return problem(status, failure.reason().name());
    }

    @ExceptionHandler(CatalogFailure.class)
    ResponseEntity<Map<String, Object>> catalog(CatalogFailure failure) {
        var status = switch (failure.reason()) {
            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case STALE_VERSION, ARCHIVED, IDEMPOTENCY_CONFLICT -> HttpStatus.CONFLICT;
            default -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return problem(status, failure.reason().name());
    }

    @ExceptionHandler(AccountFailure.class)
    ResponseEntity<Map<String, Object>> account(AccountFailure failure) {
        var status = switch (failure.reason()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case KEY_REUSED, STALE_VERSION, ARCHIVED -> HttpStatus.CONFLICT;
            default -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        String code = switch (failure.reason()) {
            case NOT_FOUND -> "RESOURCE_NOT_FOUND";
            case KEY_REUSED -> "IDEMPOTENCY_CONFLICT";
            default -> failure.reason().name();
        };
        return problem(status, code);
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<Map<String, Object>> unavailable() {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "UNAVAILABLE");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> unexpected() {
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR");
    }

    private ResponseEntity<Map<String, Object>> problem(HttpStatus status, String code) {
        if (status.is5xxServerError()) {
            // Only server-defined fields. Exception messages may include SQL, input or identifiers.
            LOG.error("API failure status={} code={}", status.value(), code);
        }
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(Map.of("status", status.value(), "type", "about:blank",
                        "title", status.getReasonPhrase(), "code", code));
    }
}
