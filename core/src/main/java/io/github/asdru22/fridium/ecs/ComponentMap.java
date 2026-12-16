package io.github.asdru22.fridium.ecs;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class ComponentMap {

    private final Map<Class<? extends Component>, Component> components = new HashMap<>();

    <T extends Component> void put(Class<T> type, T instance) {
        components.put(Objects.requireNonNull(type), type.cast(instance));
    }

    <T extends Component> Optional<T> find(Class<T> type) {
        return Optional.ofNullable(get(type));
    }

    /**
     * The component of that type, or null.
     */
    <T extends Component> T get(Class<T> type) {
        return type.cast(components.get(type));
    }

    void remove(Class<? extends Component> type) {
        components.remove(type);
    }

    /**
     * Removes every component that is a {@code kind}, such as all those implementing one marker interface.
     */
    void removeAll(Class<?> kind) {
        components.values().removeIf(kind::isInstance);
    }

    boolean has(Class<? extends Component> type) {
        return components.containsKey(type);
    }
}
