package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.content.BaseStats;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * One player's hero's stats before items, skills and effects: those of its {@link HeroDef}, but for the ones changed for
 * good by a command. The server's decides; the client keeps a mirror of it.
 */
public final class HeroBaseStats {
    /**
     * How far from 0 a changed stat can get, either way.
     */
    public static final int MOST = 100_000;

    private final BaseStats original;
    private final Map<Stat, Double> changes = new EnumMap<>(Stat.class);
    /**
     * {@link #original} with the {@link #changes}.
     */
    private BaseStats current;

    public HeroBaseStats(HeroDef def) {
        original = def.stats();
        current = original;
    }

    /**
     * The stats as they are now.
     */
    public BaseStats current() {
        return current;
    }

    /**
     * What {@code stat} is now; 0 if the hero has none of it.
     */
    public double get(Stat stat) {
        return valueIn(current, stat);
    }

    /**
     * What every hero of its class starts with.
     */
    public double original(Stat stat) {
        return valueIn(original, stat);
    }

    private static double valueIn(BaseStats stats, Stat stat) {
        var value = stats.get(stat);
        return value == null ? 0 : value;
    }

    /**
     * Makes {@code stat} {@code value}, as near as its own limits and {@link #MOST} let it. The {@link #original} value
     * is no change, so it follows its class again.
     */
    public void set(Stat stat, double value) {
        put(stat, value);
        rebuild();
    }

    /**
     * The changed stats and what they are now; read only.
     */
    public Map<Stat, Double> changes() {
        return Collections.unmodifiableMap(changes);
    }

    /**
     * Forgets every change and makes those of {@code changes} instead, each as {@link #set} does.
     */
    public void replaceChanges(Map<Stat, Double> changes) {
        this.changes.clear();
        changes.forEach(this::put);
        rebuild();
    }

    private void put(Stat stat, double value) {
        double kept = Math.clamp(stat.clamp(value), -MOST, MOST);
        if (kept == original(stat)) changes.remove(stat);
        else changes.put(stat, kept);
    }

    private void rebuild() {
        var values = new EnumMap<Stat, Double>(Stat.class);
        values.putAll(original.values());
        values.putAll(changes);
        current = new BaseStats(values);
    }
}
