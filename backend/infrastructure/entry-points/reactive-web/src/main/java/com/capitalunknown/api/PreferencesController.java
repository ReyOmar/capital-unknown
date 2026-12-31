package com.capitalunknown.api;

import com.capitalunknown.model.owner.Preferences;
import com.capitalunknown.usecase.owner.PreferenceService;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.security.Principal;

import static com.capitalunknown.api.RequestFields.badRequest;
import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;
import static com.capitalunknown.api.RequestFields.version;

@RestController
public class PreferencesController {
    public record Input(JsonNode theme, JsonNode textSize, JsonNode contrast, JsonNode reducedMotion,
                        JsonNode privacy, JsonNode version) {}

    private final PreferenceService service;

    public PreferencesController(PreferenceService service) {
        this.service = service;
    }

    @PutMapping("/api/v1/users/me/preferences")
    Mono<Preferences> save(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody Input input) {
        try {
            var change = new Preferences(Preferences.Theme.valueOf(text(input.theme())),
                    Preferences.Size.valueOf(text(input.textSize())), flag(input.contrast()),
                    flag(input.reducedMotion()), flag(input.privacy()), version(input.version()));
            return service.save(owner(user), uuid(key), change);
        } catch (IllegalArgumentException invalid) {
            throw badRequest();
        }
    }

    private boolean flag(JsonNode value) {
        if (value == null || !value.isBoolean()) {
            throw badRequest();
        }
        return value.booleanValue();
    }
}
