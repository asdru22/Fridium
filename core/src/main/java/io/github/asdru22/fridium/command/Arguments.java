package io.github.asdru22.fridium.command;

import java.util.Map;
import java.util.Optional;

/**
 * The values given for a command's {@link Param}s.
 */
public final class Arguments {
    private final Map<Param<?>, Object> values;

    Arguments(Map<Param<?>, Object> values) {
        this.values = Map.copyOf(values);
    }

    /**
     * The value given for {@code param}, empty if it was left out.
     */
    @SuppressWarnings("unchecked")
    public <T> Optional<T> find(Param<T> param) {
        // Syntax only puts what the param itself parsed.
        return Optional.ofNullable((T) values.get(param));
    }

    /**
     * The value given for {@code param}, which its command requires.
     */
    public <T> T get(Param<T> param) {
        return find(param).orElseThrow();
    }
}
