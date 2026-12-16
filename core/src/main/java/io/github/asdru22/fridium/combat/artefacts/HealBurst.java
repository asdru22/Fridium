package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;

import java.util.Map;

/**
 * Heals its wearer and every living ally within {@code radius} tiles by {@code amount} health, up to their maximum.
 * Foes are left alone.
 */
public record HealBurst(double amount, float radius) implements ArtefactAction {
    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t ->
            use.targets().eachAlly(use.user(), t.pos, radius, ally -> use.hits().healing().heal(use.user(), ally, amount)));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("heal", amount, "radius", (double) radius);
    }
}
