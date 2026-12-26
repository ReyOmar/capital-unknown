package com.capitalunknown.api;

import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.usecase.catalog.CatalogUseCases;
import com.capitalunknown.usecase.catalog.CatalogUseCases.Change;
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
import java.util.LinkedHashMap;
import java.util.Map;

import static com.capitalunknown.api.RequestFields.owner;
import static com.capitalunknown.api.RequestFields.text;
import static com.capitalunknown.api.RequestFields.uuid;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogUseCases catalog;

    public CatalogController(CatalogUseCases catalog) {
        this.catalog = catalog;
    }

    public record Category(JsonNode name, JsonNode color, JsonNode icon, JsonNode kind) {}
    public record Tag(JsonNode name, JsonNode color, JsonNode icon) {}
    public record Edit(JsonNode name, JsonNode color, JsonNode icon, JsonNode archived, JsonNode version) {}

    @GetMapping("/{resource:categories|tags}")
    Flux<Map<String, Object>> list(Principal user, @PathVariable("resource") String resource,
                                   @RequestParam(name = "archived", defaultValue = "false") String archived) {
        if (!"true".equals(archived) && !"false".equals(archived)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return catalog.list(owner(user), resource.equals("tags"), Boolean.parseBoolean(archived)).map(this::view);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    Mono<Map<String, Object>> category(Principal user, @RequestHeader("Idempotency-Key") String key,
                                       @RequestBody Category body) {
        var kind = switch (text(body.kind())) {
            case "INCOME" -> Item.Kind.INCOME;
            case "EXPENSE" -> Item.Kind.EXPENSE;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        };
        var style = new Item.Style(text(body.name()), text(body.color()), text(body.icon()));
        return catalog.save(owner(user), uuid(key), new Change(null, kind, style, false, 0)).map(this::view);
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    Mono<Map<String, Object>> tag(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody Tag body) {
        var style = new Item.Style(text(body.name()), text(body.color()), text(body.icon()));
        return catalog.save(owner(user), uuid(key), new Change(null, Item.Kind.TAG, style, false, 0)).map(this::view);
    }

    @PatchMapping("/{resource:categories|tags}/{id}")
    Mono<Map<String, Object>> edit(Principal user, @PathVariable("resource") String resource,
                                   @PathVariable("id") String id, @RequestHeader("Idempotency-Key") String key,
                                   @RequestBody Edit body) {
        if (body.archived() == null || !body.archived().isBoolean() || body.version() == null
                || !body.version().isIntegralNumber() || !body.version().canConvertToLong()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var style = new Item.Style(text(body.name()), text(body.color()), text(body.icon()));
        var change = new Change(uuid(id), resource.equals("tags") ? Item.Kind.TAG : null, style,
                body.archived().booleanValue(), body.version().longValue());
        return catalog.save(owner(user), uuid(key), change).map(this::view);
    }

    private Map<String, Object> view(Item item) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", item.id());
        result.put("name", item.style().name());
        result.put("color", item.style().color());
        result.put("icon", item.style().icon());
        if (item.kind() != Item.Kind.TAG) {
            result.put("kind", item.kind());
        }
        result.put("archived", item.archived());
        result.put("version", item.version());
        return result;
    }
}
