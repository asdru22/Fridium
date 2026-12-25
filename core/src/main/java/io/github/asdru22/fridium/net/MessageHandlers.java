package io.github.asdru22.fridium.net;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * What one end does with each {@link Protocol} message it receives, looked up by the message's class, so a new message
 * means one more {@link #on} line and no edit to the code that receives. {@code C} is what a handler needs besides the
 * message, such as the sender's connection id on the server. A message without a handler, such as one meant for another
 * screen, is ignored.
 */
public final class MessageHandlers<C> {
    private final Map<Class<?>, BiConsumer<C, Object>> handlers = new HashMap<>();

    /**
     * Handles every message of exactly class {@code type} with {@code handler}.
     *
     * @throws IllegalStateException if {@code type} already has a handler
     */
    public <M> MessageHandlers<C> on(Class<M> type, BiConsumer<C, ? super M> handler) {
        BiConsumer<C, Object> cast = (context, message) -> handler.accept(context, type.cast(message));
        if (handlers.putIfAbsent(type, cast) != null) throw new IllegalStateException("Two handlers for " + type);
        return this;
    }

    /**
     * The handling of {@code message} with {@code context}, to run later, for instance on another thread; empty if
     * nothing handles it.
     */
    public Optional<Runnable> bind(C context, Object message) {
        var handler = handlers.get(message.getClass());
        return handler == null ? Optional.empty() : Optional.of(() -> handler.accept(context, message));
    }

    /**
     * Handles {@code message} now, or does nothing if nothing handles it. True if something handled it.
     */
    public boolean handle(C context, Object message) {
        var handler = handlers.get(message.getClass());
        if (handler == null) return false;
        handler.accept(context, message);
        return true;
    }
}
