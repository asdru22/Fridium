package io.github.asdru22.fridium.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistryTest {
    private record Def(String id) {
    }

    @Test
    void findsByKeyInRegistrationOrder() {
        var registry = new Registry<>("def", Def::id);
        var a = registry.register(new Def("a"));
        var b = registry.register(new Def("b"));
        assertSame(a, registry.get("a"));
        assertEquals(List.of(a, b), registry.all());
        assertThrows(UnsupportedOperationException.class, () -> registry.all().add(new Def("c")));
    }

    @Test
    void refusesDuplicatesAndUnknownKeys() {
        var registry = new Registry<>("def", Def::id);
        registry.register(new Def("a"));
        assertThrows(IllegalStateException.class, () -> registry.register(new Def("a")));
        var unknown = assertThrows(IllegalArgumentException.class, () -> registry.get("b"));
        assertEquals("Unknown def b", unknown.getMessage());
    }

    /**
     * Every content class, sub-packages included, from the game's classes only: the tests' are not content.
     */
    @Test
    void findsEveryContentClass() {
        var classes = ContentClasses.all();
        assertTrue(classes.contains(Registry.class));
        assertTrue(classes.contains(io.github.asdru22.fridium.content.items.PaladinWeapons.class));
        assertTrue(classes.contains(io.github.asdru22.fridium.content.items.ItemDef.Bonus.class));
        assertFalse(classes.contains(RegistryTest.class));
        assertFalse(classes.stream().anyMatch(c -> c.getName().matches(".*\\$\\d.*")), "no anonymous classes");
    }

    /**
     * Item constants live in group classes, not in {@code Items}; the first lookup still finds them all.
     */
    @Test
    void firstLookupLoadsConstantsKeptInOtherClasses() {
        assertTrue(io.github.asdru22.fridium.content.items.Items.all().size() > 1);
    }

    @Test
    void firstLookupFailsWhenARequiredKeyIsMissing() {
        var registry = new Registry<>("def", Def::id).requiring("a", "b");
        registry.register(new Def("a"));
        var missing = assertThrows(IllegalStateException.class, registry::all);
        assertEquals("No def for b", missing.getMessage());
    }
}
