package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.content.props.PropDef;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
     * The props each client was told of and not that they are gone, by connection id and then network id.
     */
    private final Map<Integer, Map<Integer, Protocol.PropState>> props = new HashMap<>();

    /**
     * An outbox whose connected clients are {@code connections}.
     */
    public RecordingOutbox(int... connections) {
        this.connections = connections.clone();
    }

    @Override
    public void toOne(int connection, Object message) {
        sent.add(new Sent(connection, message));
        follow(connection, message);
    }

    @Override
    public void toAll(Object message) {
        sent.add(new Sent(ALL, message));
        for (int connection : connections) follow(connection, message);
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

    private void follow(int connection, Object message) {
        var known = props.computeIfAbsent(connection, c -> new LinkedHashMap<>());
        switch (message) {
            case Protocol.LevelData level -> known.clear();
            case Protocol.PropState state -> known.put(state.id, state);
            case Protocol.PropGone gone -> known.remove(gone.id);
            default -> {
            }
        }
    }

    /**
     * The {@code prop}s that stand in the level of the client of {@code connection} now, as it was told last, in the
     * order it was first told of them. {@link #clear} forgets none.
     */
    public List<Protocol.PropState> props(int connection, PropDef prop) {
        return props.getOrDefault(connection, Map.of()).values().stream().filter(s -> prop.id().equals(s.prop)).toList();
    }

    /**
     * Forgets every message, but not what clients know by them ({@link #props}).
     */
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
