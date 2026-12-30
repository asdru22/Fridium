package io.github.asdru22.fridium.combat;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Every cooldown one entity has running, keyed by what it cools down: an ability id, or an artefact
 * ({@link #artefact}). The one place time is counted for abilities and artefacts alike, so callers only ask
 * {@link #ready} and {@link #start}; {@link io.github.asdru22.fridium.systems.ability.CooldownSystem} ticks it. A
 * cooldown that runs out is forgotten, so an id never started is ready.
 */
public final class Cooldowns {
    private final Map<String, Entry> running = new LinkedHashMap<>();

    /**
     * The cooldown id of the artefact with item id {@code item}: its own, not its slot's, so moving it to the other slot
     * does not make it ready.
     */
    public static String artefact(String item) {
        return "artefact." + item;
    }

    public boolean ready(String id) {
        return !running.containsKey(id);
    }

    /**
     * Starts {@code id}'s cooldown of {@code seconds}, replacing any running one. 0 or less leaves it ready.
     */
    public void start(String id, float seconds) {
        if (seconds <= 0) running.remove(id);
        else running.put(id, new Entry(seconds, seconds));
    }

    /**
     * Sets {@code id} to {@code left} seconds out of {@code total}, as a client copies them from the server.
     */
    public void set(String id, float left, float total) {
        if (left <= 0 || total <= 0) running.remove(id);
        else running.put(id, new Entry(left, total));
    }

    /**
     * Takes {@code seconds} off {@code id}'s running cooldown; nothing for one that is ready.
     */
    public void shorten(String id, float seconds) {
        entry(id).ifPresent(e -> set(id, e.left - seconds, e.total));
    }

    /**
     * Counts every cooldown down by {@code delta} seconds, forgetting those that run out.
     */
    public void tick(float delta) {
        running.replaceAll((id, e) -> new Entry(e.left - delta, e.total));
        running.values().removeIf(e -> e.left <= 0);
    }

    /**
     * Seconds before {@code id} is ready, 0 when it is.
     */
    public float left(String id) {
        return entry(id).map(e -> e.left).orElse(0f);
    }

    /**
     * Seconds {@code id}'s running cooldown lasts in all, 0 when it is ready.
     */
    public float total(String id) {
        return entry(id).map(e -> e.total).orElse(0f);
    }

    /**
     * How much of {@code id}'s cooldown is still to run, from 1 just after it started to 0 when ready.
     */
    public float fraction(String id) {
        return entry(id).map(e -> Math.clamp(e.left / e.total, 0, 1)).orElse(0f);
    }

    /**
     * {@code id}'s running cooldown; empty when it is ready.
     */
    private Optional<Entry> entry(String id) {
        return Optional.ofNullable(running.get(id));
    }

    /**
     * The ids cooling down, in the order they started.
     */
    public Set<String> running() {
        return Collections.unmodifiableSet(running.keySet());
    }

    public void clear() {
        running.clear();
    }

    private record Entry(float left, float total) {
    }
}
