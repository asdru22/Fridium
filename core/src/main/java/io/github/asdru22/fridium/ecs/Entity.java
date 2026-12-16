package io.github.asdru22.fridium.ecs;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public final class Entity {
    private final ComponentMap components = new ComponentMap();

    public <T extends Component> Entity addComponent(Class<T> type, T component) {
        components.put(type, component);
        return this;
    }

    public <T extends Component> Optional<T> getComponent(Class<T> type) {
        return components.find(type);
    }

    /**
     * The component of that type, or null: for {@link World}'s queries, which skip the {@link Optional}.
     */
    <T extends Component> T get(Class<T> type) {
        return components.get(type);
    }

    /**
     * Returns the component of that type, adding the one {@code factory} makes if the entity has none.
     */
    public <T extends Component> T getOrAdd(Class<T> type, Supplier<T> factory) {
        return getComponent(type).orElseGet(() -> {
            var component = factory.get();
            addComponent(type, component);
            return component;
        });
    }

    public Entity removeComponent(Class<? extends Component> type) {
        components.remove(type);
        return this;
    }

    /**
     * Removes every component that is a {@code kind}, such as all those implementing one marker interface.
     */
    public Entity removeComponents(Class<?> kind) {
        components.removeAll(kind);
        return this;
    }

    public boolean hasComponent(Class<? extends Component> type) {
        return components.has(type);
    }

    public <A extends Component, B extends Component, R> Optional<R> with(
        Class<A> a, Class<B> b, BiFunction<A, B, Optional<R>> f) {
        return getComponent(a).flatMap(x -> getComponent(b).flatMap(y -> f.apply(x, y)));
    }
}
