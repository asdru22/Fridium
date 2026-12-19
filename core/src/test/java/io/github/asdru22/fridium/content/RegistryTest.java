package io.github.asdru22.fridium.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistryTest {
    private record Def(String id) {
    }

    /**
     * Registers {@link #A} into {@link #REGISTRY} while it initializes, as a content group class does.
     */
    static final class Holder {
        static final Def A = REGISTRY.register(new Def("held"));
    }

    private static final Registry<String, Def> REGISTRY = new Registry<>("def", Def::id)
        .loadingPackageOf(Holder.class);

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

    @Test
    void firstLookupLoadsHolderClasses() {
        assertSame(Holder.A, REGISTRY.get("held"));
    }

    @Test
    void findsTheNamedClassesOfAPackageFromWhereTheAnchorWasLoaded() {
        var classes = ContentClasses.inPackageOf(Holder.class);
        assertTrue(classes.contains(Holder.class));
        assertTrue(classes.contains(RegistryTest.class));
        assertFalse(classes.contains(Registry.class), "the game's classes come from another folder");
        assertTrue(ContentClasses.inPackageOf(Registry.class).contains(Registry.class));
        assertFalse(ContentClasses.inPackageOf(Registry.class).contains(RegistryTest.class));
    }

    @Test
    void firstLookupFailsWhenARequiredKeyIsMissing() {
        var registry = new Registry<>("def", Def::id).requiring("a", "b");
        registry.register(new Def("a"));
        var missing = assertThrows(IllegalStateException.class, registry::all);
        assertEquals("No def for b", missing.getMessage());
    }
}
