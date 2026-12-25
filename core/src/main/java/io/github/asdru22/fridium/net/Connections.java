package io.github.asdru22.fridium.net;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Every client's {@link Link}, whichever {@link Acceptor} it came through, each under an id of its own: the server knows
 * clients by these ids alone.
 */
public final class Connections implements Outbox {
    private final Map<Integer, Link> links = new ConcurrentHashMap<>();
    private final AtomicInteger last = new AtomicInteger();

    /**
     * Adds a client and returns its id: 1 or more, never used before.
     */
    public int add(Link link) {
        int id = last.incrementAndGet();
        links.put(id, link);
        return id;
    }

    public void remove(int connection) {
        links.remove(connection);
    }

    public boolean contains(int connection) {
        return links.containsKey(connection);
    }

    @Override
    public void toOne(int connection, Object message) {
        var link = links.get(connection);
        if (link != null) link.send(message);
    }

    @Override
    public void toAll(Object message) {
        links.values().forEach(link -> link.send(message));
    }

    @Override
    public int[] connections() {
        return links.keySet().stream().mapToInt(Integer::intValue).toArray();
    }
}
