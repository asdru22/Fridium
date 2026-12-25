package io.github.asdru22.fridium.net.rtc;

import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Puts {@link io.github.asdru22.fridium.net.Fleeting} messages back in their place among the others. They come over a
 * channel of their own that may lose or swap them, so one may arrive after a newer one, or on the wrong side of a
 * {@link io.github.asdru22.fridium.net.Milestone}: a snapshot of the level the party just left, which would fill the
 * new level with its mobs, or the first one of the new level before the level itself. The sender stamps each with its
 * number and with the milestones sent before it; what is late is dropped, what is early waits.
 */
final class FleetingGate<M> {
    /**
     * Messages that may wait for a milestone; past it the oldest go, as newer ones replace them. Two seconds of
     * snapshots.
     */
    static final int WAITING = 60;

    private final Consumer<M> out;
    /**
     * By number.
     */
    private final TreeMap<Integer, Early<M>> early = new TreeMap<>();
    /**
     * Number of the last message handed on; the first one is 0.
     */
    private int last = -1;
    /**
     * Milestones that arrived.
     */
    private int passed;

    /**
     * Hands messages on to {@code out}.
     */
    FleetingGate(Consumer<M> out) {
        this.out = out;
    }

    /**
     * {@code message} arrived, the {@code number}th of its channel, sent after {@code milestones} milestones.
     */
    void add(int number, int milestones, M message) {
        if (number <= last || milestones < passed) return;
        if (milestones == passed) {
            last = number;
            out.accept(message);
            return;
        }
        early.put(number, new Early<>(milestones, message));
        if (early.size() > WAITING) early.pollFirstEntry();
    }

    /**
     * A milestone arrived and was handed on: what waited for it follows.
     */
    void milestone() {
        passed++;
        while (!early.isEmpty() && early.firstEntry().getValue().milestones <= passed) {
            var next = early.pollFirstEntry();
            add(next.getKey(), next.getValue().milestones, next.getValue().message);
        }
    }

    private record Early<M>(int milestones, M message) {
    }
}
