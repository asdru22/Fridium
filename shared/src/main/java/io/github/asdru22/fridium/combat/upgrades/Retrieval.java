package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Walking over an arrow of its own that lies in the ground gives a hero {@code mana}, once per arrow. The arrow stays; one
 * walked over with full mana keeps what it has to give.
 */
public record Retrieval(double mana) implements RainUpgrade {
    @Override
    public void walkedOver(Entity self, ProjectileComponent arrow) {
        if (arrow.drained) return;
        self.getComponent(ManaComponent.class).filter(m -> m.current() < m.max()).ifPresent(m -> {
            m.restore(mana);
            arrow.drained = true;
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("mana", mana);
    }
}
