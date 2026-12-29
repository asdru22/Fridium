package io.github.asdru22.fridium.net;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An {@link Outbox} for tests: keeps every message sent, with who it went to, instead of sending it.
 */
public final class RecordingOutbox implements Outbox {
    /**
     * Connection a message sent to everyone is recorded under.
     */
    public static final int ALL = -1;
    private final int[] connections;
    private final List<Sent> sent = new ArrayList<>();

    /**
     * An outbox whose connected clients are {@code connections}.
     */
    public RecordingOutbox(int... connections) {
        this.connections = connections.clone();
    }

    @Override
    public void toOne(int connection, Object message) {
        sent.add(new Sent(connection, message));
    }

    @Override
    public void toAll(Object message) {
        sent.add(new Sent(ALL, message));
    }

    @Override
    public int[] connections() {
        return connections.clone();
    }

    /**
     * Every message sent to {@code connection} alone, in order.
     */
    public List<Object> to(int connection) {
        return sent.stream().filter(s -> s.connection == connection).map(Sent::message).toList();
    }

    /**
     * Every message of {@code type} sent to {@code connection} alone, in order.
     */
    public <T> List<T> to(int connection, Class<T> type) {
        return to(connection).stream().filter(type::isInstance).map(type::cast).toList();
    }

    /**
     * The classes of every message sent to {@code connection} alone, in order.
     */
    public List<Class<?>> kindsTo(int connection) {
        return to(connection).stream().<Class<?>>map(Object::getClass).toList();
    }

    public void clear() {
        sent.clear();
    }

    @Override
    public String toString() {
        return Arrays.toString(sent.toArray());
    }

    private record Sent(int connection, Object message) {
    }
}
