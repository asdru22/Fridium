package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Server side, on whatever players hurt: how much damage each player dealt to it, by connection id, as
 * {@link io.github.asdru22.fridium.combat.HitResolver#land} credits it through
 * {@link io.github.asdru22.fridium.combat.Credit}. One number per player who hurt it, so it stays as small as the room.
 * Rewards on death are split by it.
 */
public final class DamageLedgerComponent implements Component {
    /**
     * Damage dealt by connection id, in the order players first dealt some.
     */
    private final Map<Integer, Double> damage = new LinkedHashMap<>();

    /**
     * Adds {@code amount} damage to what the player of {@code connection} dealt. Ignores amounts that are not positive.
     */
    public void record(int connection, double amount) {
        if (amount > 0) damage.merge(connection, amount, Double::sum);
    }

    /**
     * Calls {@code each} with every player who dealt damage and how much, in the order they first dealt some.
     */
    public void forEach(Entry each) {
        damage.forEach(each::accept);
    }

    /**
     * Damage the player of {@code connection} dealt; 0 if none.
     */
    public double damageBy(int connection) {
        return damage.getOrDefault(connection, 0.0);
    }

    /**
     * The player who dealt the most damage, the first to deal some among equals; empty if nobody dealt any.
     */
    public OptionalInt top() {
        int best = -1;
        double most = 0;
        for (var entry : damage.entrySet()) {
            if (entry.getValue() <= most) continue;
            most = entry.getValue();
            best = entry.getKey();
        }
        return best < 0 ? OptionalInt.empty() : OptionalInt.of(best);
    }

    /**
     * Damage every player dealt together.
     */
    public double total() {
        double sum = 0;
        for (double d : damage.values()) sum += d;
        return sum;
    }

    @FunctionalInterface
    public interface Entry {
        void accept(int connection, double damage);
    }
}
