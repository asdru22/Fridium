package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * What the totem heals past full health becomes a shield ({@link AbsorbComponent}) that grows up to {@code share} of
 * the ally's max health (0.1 for 10%) and lasts {@code seconds} after it last grew or would have. A bigger shield the
 * ally already has is not made smaller.
 */
public record Overflow(double share, float seconds) implements TotemUpgrade {
    @Override
    public void overhealed(Entity ally, double over) {
        ally.getComponent(HealthComponent.class).ifPresent(health -> {
            var shield = ally.getOrAdd(AbsorbComponent.class, () -> new AbsorbComponent(0, seconds));
            shield.amount = Math.max(shield.amount, Math.min(health.max() * share, shield.amount + over));
            shield.left = Math.max(shield.left, seconds);
        });
    }

    /**
     * Whatever gave the shield: nothing tells its share from another's.
     */
    @Override
    public void forgotten(Entity self) {
        self.removeComponent(AbsorbComponent.class);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("share", share * 100, "seconds", (double) seconds);
    }
}
