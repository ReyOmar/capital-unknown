package com.capitalunknown.model.catalog;

import com.capitalunknown.model.catalog.CatalogFailure.Reason;

import java.util.Locale;
import java.util.UUID;

public record Item(UUID id, Kind kind, Style style, boolean archived, long version) {
    public enum Kind {
        EXPENSE, INCOME, TAG
    }

    public record Style(String name, String color, String icon) {
        public Style {
            name = clean(name, Reason.INVALID_NAME);
            icon = clean(icon, Reason.INVALID_ICON);
            if (color == null || !color.matches("#[0-9a-fA-F]{6}")) {
                throw new CatalogFailure(Reason.INVALID_COLOR);
            }
            color = color.toUpperCase(Locale.ROOT);
        }

        private static String clean(String text, Reason reason) {
            if (text == null || text.isBlank() || text.codePointCount(0, text.length()) > 150
                    || text.codePoints().anyMatch(Character::isISOControl)) {
                throw new CatalogFailure(reason);
            }
            return text.strip();
        }
    }

    public Item revise(Style next, boolean archive, long expected) {
        if (version != expected) {
            throw new CatalogFailure(Reason.STALE_VERSION);
        }
        if (archived) {
            throw new CatalogFailure(Reason.ARCHIVED);
        }
        return new Item(id, kind, next, archive, version + 1);
    }
}
