package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * Server side: health the entity got back this tick. {@link io.github.asdru22.fridium.combat.Healing#heal} adds to it;
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem} sends it to clients, which show it, and resets it.
 */
public final class HealsTakenComponent implements Component {
    /**
     * All of it, whoever gave it.
     */
    public double amount;
    /**
     * The part each player gave, by connection id ({@link Credit}).
     */
    private final Map<Integer, Double> byPlayer = new HashMap<>();

    /**
     * {@code healer}, which may be null, gave back {@code healed} health.
     */
    public void add(Entity healer, double healed) {
        amount += healed;
        Credit.ownerOf(healer).ifPresent(player -> byPlayer.merge(player, healed, Double::sum));
    }

    /**
     * The health the player of {@code connection} gave back; 0 if none.
     */
    public double healedBy(int connection) {
        return byPlayer.getOrDefault(connection, 0.0);
    }

    public void clear() {
        amount = 0;
        byPlayer.clear();
    }
}
