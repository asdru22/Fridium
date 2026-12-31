package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Heals its wearer and every living ally within {@code reach} by {@code amount} health at level 1, more
 * for an artefact of a higher level, up to their maximum. Foes are left alone.
 */
public record HealBurst(double amount, ReachShape reach) implements ArtefactAction {
    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t ->
            use.targets().eachAlly(use.user(), HitboxComponent.middle(use.user(), t.pos), reach, ally -> use.hits().healing().heal(use.user(), ally,
                amount * use.strength().heal())));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        return Map.of("heal", amount * strength.heal(), "radius", (double) reach.width());
    }
}
