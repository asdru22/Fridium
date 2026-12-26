package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Server side, on whatever players hit: how much damage each player dealt to it, by connection id, as
 * {@link io.github.asdru22.fridium.combat.HitResolver#land} credits it through
 * {@link io.github.asdru22.fridium.combat.Credit}. One number per player who landed a hit on it, 0 if none of them did
 * damage, so it stays as small as the room. Says who shares the rewards on death.
 */
public final class DamageLedgerComponent implements Component {
    /**
     * Damage dealt by connection id, in the order players first landed a hit.
     */
    private final Map<Integer, Double> damage = new LinkedHashMap<>();

    /**
     * The player of {@code connection} landed a hit that took {@code amount} health, which may be 0; a negative one
     * counts as 0.
     */
    public void record(int connection, double amount) {
        damage.merge(connection, Math.max(0, amount), Double::sum);
    }

    /**
     * The connection id of every player who landed a hit, in the order they first did.
     */
    public Set<Integer> players() {
        return Collections.unmodifiableSet(damage.keySet());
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
}
