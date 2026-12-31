package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.JudgementAbility;
import io.github.asdru22.fridium.content.abilities.JudgementUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * When the marked foe dies, the foe nearest it within {@code reach} gets the mark, for its full time.
 */
public record PassingJudgement(ReachShape reach) implements JudgementUpgrade {
    @Override
    public void markedDied(World world, Entity caster, Entity foe) {
        foe.getComponent(TransformComponent.class)
            .flatMap(t -> JudgementAbility.nearestFoe(world, caster, HitboxComponent.middle(foe, t.pos), reach))
            .ifPresent(next -> JudgementAbility.mark(caster, next));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("radius", (double) reach.width());
    }
}
