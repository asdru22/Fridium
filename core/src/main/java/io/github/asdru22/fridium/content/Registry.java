package io.github.asdru22.fridium.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Every definition of one kind of content, by key, in the order they registered. A definition registers itself: the
 * factory that builds a content constant (such as {@code DecoDef.of}) hands it to {@link #register}, so a new constant
 * needs no second line anywhere. Record constructors do not register, so tests can build one-off definitions.
 * <p>
 * A registry lives in its content class (such as {@code Decos.REGISTRY}), declared before the constants: they
 * register while that class is being initialized. Constants kept in other classes of the same package (item groups,
 * skill classes) are found with {@link #loadingPackageOf}; they are initialized on the first lookup, so whichever class
 * the game touches first, a lookup sees them all, and a new class in the package needs no line anywhere either.
 *
 * @param <K> what a definition is found by: an id from the network or a saved map, or a hero class
 * @param <T> the definition
 */
public final class Registry<K, T> {
    private final String kind;
    private final Function<T, K> key;
    private final Map<K, T> byKey = new HashMap<>();
    private final List<T> ordered = new ArrayList<>();
    private final List<T> view = Collections.unmodifiableList(ordered);
    private Class<?> anchor;
    private List<K> required = List.of();
    /**
     * Set once every holder is initialized; the server and client threads both look definitions up.
     */
    private volatile boolean loaded;

    /**
     * @param kind what one definition is called in error messages, such as {@code "block"}
     * @param key  the key each definition is found by; must be unique
     */
    public Registry(String kind, Function<T, K> key) {
        this.kind = kind;
        this.key = key;
    }

    /**
     * Makes the first lookup initialize every class in the package of {@code anchor} first
     * ({@link ContentClasses#initializePackageOf}), so the constants they hold have registered. {@code anchor} is
     * usually the content class holding this registry.
     */
    public Registry<K, T> loadingPackageOf(Class<?> anchor) {
        this.anchor = anchor;
        return this;
    }

    /**
     * Makes the first lookup fail unless a definition registered for each of {@code keys}, such as every
     * {@code HeroClass}.
     */
    @SafeVarargs
    public final Registry<K, T> requiring(K... keys) {
        required = List.of(keys);
        return this;
    }

    /**
     * Adds {@code def}; called by the factory that builds it, which returns what this returns.
     *
     * @throws IllegalStateException if another definition already has its key
     */
    public <D extends T> D register(D def) {
        var k = key.apply(def);
        if (byKey.putIfAbsent(k, def) != null) throw new IllegalStateException("Duplicate " + kind + " " + k);
        ordered.add(def);
        return def;
    }

    /**
     * Takes {@code def} out again, so a test can register definitions of its own for the length of one test class
     * without them showing up in {@link #all} for the next.
     */
    public void unregister(T def) {
        if (byKey.remove(key.apply(def), def)) ordered.remove(def);
    }

    /**
     * The definition with key {@code k}, for keys that arrived over the network or from a saved map; code names
     * definitions by their constants.
     *
     * @throws IllegalArgumentException for an unknown key
     */
    public T get(K k) {
        load();
        var def = byKey.get(k);
        if (def == null) throw new IllegalArgumentException("Unknown " + kind + " " + k);
        return def;
    }

    /**
     * Every definition, in the order they registered; read-only. That order follows class initialization when
     * constants live in several classes of a {@link #loadingPackageOf} package.
     */
    public List<T> all() {
        load();
        return view;
    }

    private void load() {
        if (loaded) return;
        synchronized (this) {
            if (!loaded) initialize();
        }
    }

    private void initialize() {
        if (anchor != null) ContentClasses.initializePackageOf(anchor);
        for (var k : required)
            if (!byKey.containsKey(k)) throw new IllegalStateException("No " + kind + " for " + k);
        loaded = true;
    }
}
