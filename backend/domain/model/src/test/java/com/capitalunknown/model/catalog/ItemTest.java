package com.capitalunknown.model.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ItemTest {
    @Test
    void rejectsInvalidStylesAndStaleOrArchivedChanges() {
        var style = new Item.Style(" A ", "#aabbcc", " T ");
        assertEquals("A", style.name());
        assertEquals("#AABBCC", style.color());
        assertThrows(CatalogFailure.class, () -> new Item.Style(" ", "#123456", "T"));
        assertThrows(CatalogFailure.class, () -> new Item.Style("A", "#123456", ""));
        assertThrows(CatalogFailure.class, () -> new Item.Style("A", "#fff", "X"));
        var tag = new Item(UUID.randomUUID(), Item.Kind.TAG, style, false, 1);
        assertThrows(CatalogFailure.class, () -> tag.revise(style, false, 2));
        var archived = tag.revise(style, true, 1);
        assertThrows(CatalogFailure.class, () -> archived.revise(style, false, 2));
    }

    @Test
    void rejectsRepeatedAssociations() {
        var id = UUID.randomUUID();
        var category = UUID.randomUUID();
        var tag = UUID.randomUUID();
        assertThrows(CatalogFailure.class, () ->
                new Classification(id, 1, Item.Kind.EXPENSE, category, List.of(tag, tag)));
        assertThrows(CatalogFailure.class, () -> new Classification(id, 1, Item.Kind.TAG, category, List.of()));
        assertEquals(List.of(), new Classification(id, 1, Item.Kind.INCOME, category, List.of()).tags());
    }
}
